# Check release ordering and reuse of test products without signing or publishing.
require "yaml"

def jobs(name)
  file = File.expand_path("../../.github/workflows/#{name}.yml", __dir__)
  YAML.load_file(file).fetch("jobs")
end

def position(steps, command)
  steps.index { |step| step["run"]&.include?(command) } or raise "Missing #{command}"
end

%w[weekly-dev-build-ios beta-release release-ios].each do |workflow|
  job = workflow == "beta-release" ? "build-ios" : "build"
  steps = jobs(workflow).fetch(job).fetch("steps")
  resolve = position(steps, "resolve_ios_packages.py")
  save = steps.index { |step| step["uses"]&.start_with?("actions/cache/save@") }
  sign = position(steps, "fastlane ios build_ipa")
  raise "#{workflow} must resolve before caching and signing" unless save && resolve < save && save < sign
  raise "#{workflow} needs a package time limit" unless steps[resolve]["timeout-minutes"] == 14
end

%w[weekly-dev-build-android beta-release release-android].zip(%w[dev beta release]).each do |workflow, channel|
  job = channel == "beta" ? "build-android" : "build"
  steps = jobs(workflow).fetch(job).fetch("steps")
  build = position(steps, "build-android-release.sh #{channel}")
  upload = position(steps, "fastlane android upload_sentry_mapping")
  raise "#{workflow} must validate packages before uploading" unless build < upload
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
