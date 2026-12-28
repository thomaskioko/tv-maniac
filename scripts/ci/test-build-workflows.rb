# Check release ordering and reuse of test products without signing or publishing.
require "yaml"

def jobs(name)
  file = File.expand_path("../../.github/workflows/#{name}.yml", __dir__)
  YAML.load_file(file).fetch("jobs")
end

def position(steps, command)
  steps.index { |step| step["run"]&.include?(command) } or raise "Missing #{command}"
end

def artifact_position(steps, name, path, days: 5)
  index = steps.index do |step|
    step["uses"]&.start_with?("actions/upload-artifact@") && step.dig("with", "name") == name
  end
  raise "Missing #{name}" unless index
  inputs = steps[index].fetch("with")
  raise "Unexpected path for #{name}" unless inputs["path"] == path
  raise "#{name} must exist" unless inputs["if-no-files-found"] == "error"
  raise "#{name} should last #{days} days" unless inputs["retention-days"] == days
  index
end

%w[weekly-dev-build-ios beta-release release-ios].each do |workflow|
  job = workflow == "beta-release" ? "build-ios" : "build"
  steps = jobs(workflow).fetch(job).fetch("steps")
  resolve = position(steps, "resolve_ios_packages.py")
  save = steps.index { |step| step["uses"]&.start_with?("actions/cache/save@") }
  sign = position(steps, "fastlane ios build_ipa")
  raise "#{workflow} must resolve before caching and signing" unless save && resolve < save && save < sign
  raise "#{workflow} needs a package time limit" unless steps[resolve]["timeout-minutes"] == 14
  next if workflow == "weekly-dev-build-ios"

  channel = workflow == "beta-release" ? "beta" : "release"
  symbols = artifact_position(steps, "ios-#{channel}-dsyms", "build/tv-maniac.app.dSYM.zip")
  upload = position(steps, "fastlane ios upload_symbols")
  raise "#{workflow} must defer crash reporting" unless steps[sign]["run"].include?("skip_symbols:true")
  raise "#{workflow} must save dSYMs before crash reporting" unless sign < symbols && symbols < upload
end

%w[weekly-dev-build-android beta-release release-android].zip(%w[dev beta release]).each do |workflow, channel|
  job = channel == "beta" ? "build-android" : "build"
  steps = jobs(workflow).fetch(job).fetch("steps")
  build = position(steps, "build-android-release.sh #{channel}")
  upload = position(steps, "fastlane android upload_sentry_mapping")
  raise "#{workflow} must validate packages before uploading" unless build < upload
  next if channel == "dev"

  apk = artifact_position(steps, "android-#{channel}-apk", "app/build/outputs/apk/release/app-release.apk")
  raise "#{workflow} must save the validated APK before Sentry" unless build < apk && apk < upload
end

nightly = jobs("nightly")
producer = nightly.fetch("build-ios").fetch("steps")
position(producer, "build_tvmaniac snapshots:true")
shared = producer.any? do |step|
  step["uses"]&.start_with?("actions/upload-artifact@") &&
    step.dig("with", "name") == "ios-build-products" && step.dig("with", "path") == "ios-build-products.tar"
end
raise "The shared iOS build products are missing" unless shared
%w[ios-ui-test ios-snapshot-test].each do |name|
  job = nightly.fetch(name)
  raise "#{name} must wait for the shared build" unless Array(job["needs"]).include?("build-ios")
  steps = job.fetch("steps")
  download = steps.index do |step|
    step["uses"]&.start_with?("actions/download-artifact@") && step.dig("with", "name") == "ios-build-products"
  end
  unpack = position(steps, "tar -xf ios-build-products.tar")
  raise "#{name} must reuse the shared build" unless download && download < unpack && unpack < position(steps, "prebuilt:true")
  raise "#{name} rebuilds the app" if steps.any? { |step| step["run"]&.include?("build_tvmaniac") }
end

%w[beta-release release-android release-ios].each do |workflow|
  pipeline = jobs(workflow)
  channel = workflow == "beta-release" ? "beta" : "release"
  prepare = pipeline.fetch("prepare")
  raise "#{workflow} needs the shared changelog" unless prepare["uses"] == "./.github/workflows/release-notes.yml"
  raise "Wrong notes for #{workflow}" unless prepare.dig("with", "channel") == channel

  builds = channel == "beta" ? %w[build-android build-ios] : %w[build]
  builds.each do |name|
    raise "#{workflow} must prepare notes before #{name}" unless Array(pipeline.fetch(name)["needs"]).include?("prepare")
  end

  consumers = case workflow
              when "beta-release" then %w[deploy-play-beta deploy-firebase distribute-testflight]
              when "release-android" then %w[deploy-play-store deploy-firebase github-release]
              when "release-ios" then %w[distribute-testflight submit-app-store]
              end
  consumers.each do |name|
    steps = pipeline.fetch(name).fetch("steps")
    download = steps.index { |step| step["uses"] == "./.github/actions/download-release-notes" }
    publish = position(steps, name == "github-release" ? "gh release create" : "bundle exec fastlane")
    raise "#{workflow} must download notes before #{name}" unless download && download < publish
  end
end

prepare = jobs("release-notes").fetch("notes").fetch("steps")
artifact_position(prepare, "changelog", "build/release-notes", days: 35)

beta = jobs("beta-release")
raise "A beta preview must always generate notes" if beta.fetch("prepare").key?("if")
%w[android ios].each do |platform|
  guard = beta.fetch("build-#{platform}").fetch("if")
  raise "Beta must respect skip_#{platform}" unless guard == "${{ !inputs.skip_#{platform} }}"
end
%w[deploy-play-beta deploy-firebase deploy-testflight distribute-testflight].each do |name|
  job = beta.fetch(name)
  build = name.end_with?("testflight") ? "build-ios" : "build-android"
  unless Array(job["needs"]).include?(build) && !job.key?("if")
    raise "#{name} must wait for a successful #{build}"
  end
end
