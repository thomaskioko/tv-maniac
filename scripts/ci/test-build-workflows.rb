# Check PR builds, release ordering and reuse of test products without signing or publishing.
require "json"
require "yaml"

def jobs(name)
  file = File.expand_path("../../.github/workflows/#{name}.yml", __dir__)
  YAML.load_file(file, aliases: true).fetch("jobs")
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

def bazel_setup(steps)
  setup = steps.find { |step| step["uses"]&.start_with?("bazel-contrib/setup-bazel@") }
  setup.fetch("with")
end

root = File.expand_path("../..", __dir__)
modules = ["MODULE.bazel"] + File.read("#{root}/MODULE.bazel").scan(%r{^include\("//(.*):(.*)"\)}).map { |parts| parts.reject(&:empty?).join("/") }
Dir["#{root}/.github/workflows/*.yml"].each do |file|
  jobs(File.basename(file, ".yml")).each do |name, job|
    Array(job["steps"]).select { |step| step["uses"]&.start_with?("bazel-contrib/setup-bazel@") }.each do |step|
      input = step.dig("with", "repository-cache")
      next unless input
      patterns = input == true ? ["MODULE.bazel"] : Array(YAML.load(input))
      missed = modules.reject { |path| patterns.any? { |pattern| File.fnmatch?(pattern, path, File::FNM_PATHNAME) } }
      raise "The download cache key of #{File.basename(file)} #{name} must cover #{missed.join(", ")}" unless missed.empty?
    end
  end
end

pages = YAML.load_file(File.expand_path("../../.github/workflows/metrics-site.yml", __dir__))
refresh = pages.fetch("on") { pages.fetch(true) }.fetch("workflow_run")
raise "Refresh Pages after CI and Nightly finish on main" unless
  refresh["workflows"] == %w[CI Nightly] && refresh["types"] == ["completed"] && refresh["branches"] == ["main"]
condition = pages.dig("jobs", "build", "if")
raise "Allow Nightly completions and keep the CI push filter" unless
  condition.include?("github.event.workflow_run.name == 'Nightly'") &&
  condition.include?("github.event.workflow_run.event == 'push' && github.event.workflow_run.conclusion != 'cancelled'")

guard = jobs("dependency-guard")
generate = guard.fetch("dependency-guard")
raise "Keep the main branch checkout for baseline pull requests" unless
  generate["steps"].first.dig("with", "ref") == "${{ github.event.pull_request.head.sha || '' }}"
raise "Generate baselines without a Renovate push credential" unless
  generate.dig("permissions", "contents") == "read" &&
  generate["steps"].first.dig("with", "persist-credentials") == false &&
  generate["steps"].select { |step| step.to_s.include?("GH_COMMIT_PAT") }.all? { |step| step["if"].start_with?("github.ref == 'refs/heads/main'") }
paths = %w[app/dependencies/releaseRuntimeClasspath.txt ios-framework/dependencies/iosArm64CompileKlibraries.txt]
main_paths = generate["steps"].find { |step| step["id"] == "baselines-pr" }.dig("with", "add-paths")
raise "Restrict the main PR to the same baselines" unless main_paths.lines.map(&:strip) == paths
upload = artifact_position(generate["steps"], "renovate-baselines-${{ github.run_attempt }}", paths.join("\n"), days: 1)
raise "Only upload changed PR baselines" unless generate["steps"][upload]["if"] == "steps.baselines.outputs.changed == 'true'"
locks = guard.fetch("bazel-locks")
lock_checkout = locks["steps"].first.fetch("with")
raise "Only generate locks for Renovate, without a push credential or app keys" unless
  locks["if"] == "github.event.pull_request.user.login == 'renovate[bot]'" &&
  locks["permissions"] == { "contents" => "read" } && lock_checkout["persist-credentials"] == false &&
  lock_checkout["ref"] == "${{ github.event.pull_request.head.sha }}" && !locks.to_s.include?("secrets.")
raise "A failed lock must not block the baselines" unless locks["continue-on-error"] == true
upload = artifact_position(locks["steps"], "renovate-locks-${{ github.run_attempt }}", "MODULE.bazel.lock\nbazel/android/app/maven_lock.json", days: 1)
raise "Upload changed locks after both are generated" unless
  position(locks["steps"], ":app:bazelAndroidAppModel") < position(locks["steps"], "bazel mod deps --lockfile_mode=update") &&
  position(locks["steps"], "bazel mod deps --lockfile_mode=update") < upload &&
  locks["steps"][upload]["if"] == "steps.locks.outputs.changed == 'true'"
pins = guard.fetch("bazel-ios-pins")
pin_checkout = pins["steps"].first.fetch("with")
raise "Only generate iOS pins for Renovate when the iOS baseline changes" unless
  pins["needs"] == "dependency-guard" && generate.dig("outputs", "ios") == "${{ steps.baselines.outputs.ios }}" &&
  pins["if"] == "github.event.pull_request.user.login == 'renovate[bot]' && needs.dependency-guard.outputs.ios == 'true'"
raise "Generate iOS pins without a push credential or app keys" unless
  pins["permissions"] == { "contents" => "read" } && pin_checkout["persist-credentials"] == false &&
  pin_checkout["ref"] == "${{ github.event.pull_request.head.sha }}" && !pins.to_s.include?("secrets.")
raise "Failed iOS pins must not block the baselines" unless pins["continue-on-error"] == true
upload = artifact_position(pins["steps"], "renovate-ios-pins-${{ github.run_attempt }}", "${{ runner.temp }}/ios-pins", days: 1)
raise "Keep the bazel folder in the uploaded pins" unless
  position(pins["steps"], 'cp bazel/generated.MODULE.bazel bazel/maven_lock.json "$RUNNER_TEMP/ios-pins/bazel"') < upload
publish_file = YAML.load_file(File.expand_path("../../.github/workflows/renovate-baselines.yml", __dir__))
event = publish_file.fetch("on") { publish_file.fetch(true) }.fetch("workflow_run")
raise "Only publish after Dependency Guard on Renovate branches" unless
  event == { "workflows" => ["Dependency Guard"], "types" => ["completed"], "branches" => ["renovate/**"] }
publish = publish_file.fetch("jobs").fetch("publish-renovate-baselines")
raise "Only publish successful same-repository PRs" unless
  ["event == 'pull_request'", "conclusion == 'success'", "head_repository.full_name == github.repository"].all? do |condition|
    publish["if"].include?("github.event.workflow_run.#{condition}")
  end
steps = publish.fetch("steps")
download = steps.first.fetch("with")
raise "Download the triggering attempt's baselines" unless
  download["run-id"] == "${{ github.event.workflow_run.id }}" &&
  download["pattern"] == "renovate-*-${{ github.event.workflow_run.run_attempt }}"
checkout = steps.find { |step| step["uses"]&.start_with?("actions/checkout@") }
raise "Run only trusted scripts in the publisher" unless
  !checkout.fetch("with").key?("ref") && checkout.dig("with", "token") == "${{ secrets.GH_COMMIT_PAT }}" &&
  checkout["if"] == "steps.baselines.outputs.changed == 'true'" && steps.last["if"] == checkout["if"] &&
  steps.last.dig("env", "HEAD_SHA") == "${{ github.event.workflow_run.head_sha }}" &&
  steps.last["run"].include?("publish-renovate-baselines.sh")

ci = jobs("ci")
%w[build-android bazel-build-ios bazel-build-files-check bazel-android-check ci-script-tests].each do |name|
  job = ci.fetch(name)
  raise "#{name} must start on every PR" if job.key?("needs") || job.key?("if")
end

script_tests = ci.fetch("ci-script-tests").fetch("steps")
highlights_check = script_tests.fetch(position(script_tests, "write-whats-new.rb --check"))
raise "Check the Whats-New lines of each pull request" unless highlights_check["if"] == "github.event_name == 'pull_request'" &&
  highlights_check["run"].include?('"$BASE_SHA..$HEAD_SHA"') &&
  highlights_check.dig("env", "BASE_SHA") == "${{ github.event.pull_request.base.sha }}" &&
  highlights_check.dig("env", "HEAD_SHA") == "${{ github.event.pull_request.head.sha }}" &&
  script_tests.any? { |step| step["uses"]&.start_with?("actions/checkout@") && step.dig("with", "fetch-depth") == 0 }

android = ci.fetch("build-android").fetch("steps")
debug = android.fetch(position(android, ":app:assembleDebug"))
release = android.fetch(position(android, ":app:assembleRelease"))
raise "PRs must assemble the debug app" unless debug["if"] == "github.event_name == 'pull_request'"
raise "Only main builds the release APK and bundle" unless release["if"] == "github.ref == 'refs/heads/main'" &&
  release["run"].include?(":app:bundleRelease")

build_files = ci.fetch("bazel-build-files-check").fetch("steps")
android_checks = ci.fetch("bazel-android-check").fetch("steps")
raise "BUILD checks must only restore the cache" unless bazel_setup(build_files).fetch("cache-save") == false
raise "Android checks may save the cache only on pushes to main" unless bazel_setup(android_checks).fetch("cache-save") ==
  "${{ github.event_name == 'push' && github.ref == 'refs/heads/main' }}"

["bazel mod deps --config=ci", "check-bazel-build-files.sh"].each do |command|
  raise "#{command} must run on every PR" if build_files.fetch(position(build_files, command)).key?("if")
end
profile = android_checks.fetch(position(android_checks, "check-android-profile.sh"))
raise "Check Android on every PR" if profile.key?("if")
raise "Only main should request a benchmark APK" unless profile["run"].include?("github.ref == 'refs/heads/main' && '--benchmark'")
app_inspection = android_checks.fetch(position(android_checks, "benchmark-apk.py check-app"))
raise "Check the app APK on every PR" if app_inspection.key?("if")
raise "Build the app that the check reads" unless
  File.read(File.expand_path("check-android-profile.sh", __dir__)).match?(%r{^targets=.*//bazel/android/app:profile_app})
inspection = android_checks.fetch(position(android_checks, "benchmark.badging"))
raise "Only main should inspect the benchmark APK" unless inspection["if"] == "github.ref == 'refs/heads/main'"

android_job = ci.fetch("bazel-android-check")
restore = android_checks.find { |step| step["uses"]&.start_with?("actions/cache/restore@") }
save = android_checks.find { |step| step["uses"]&.start_with?("actions/cache/save@") }
trim = android_checks.fetch(position(android_checks, "check-bazel-disk-cache-size.sh"))
order = [restore, profile, app_inspection, inspection, trim, save].map { |step| android_checks.index(step) }
raise "Save only after Android validation and APK inspection" unless order.none?(nil) && order == order.sort

inputs = restore.fetch("with")
path = inputs.fetch("path")
setup = bazel_setup(android_checks)
flags = setup.fetch("bazelrc")
raise "Use a single Android disk cache" unless setup["disk-cache"] == false &&
  flags.include?("--disk_cache=#{path}") && save.dig("with", "path") == path
raise "Restore the generated files Gradle compares" unless flags.include?("--remote_download_outputs=all")
raise "Build on a cache miss" if inputs["fail-on-cache-miss"]
prefix = inputs.fetch("restore-keys")
raise "Refresh the cache for production sources" unless %w[commonMain androidMain main].all? do |source_set|
  inputs.fetch("key").include?("**/src/#{source_set}/**")
end
raise "Refresh the cache when the build flags change" unless inputs.fetch("key").include?("scripts/ci/check-android-profile.sh")
raise "Refresh the cache for the benchmark manifest" unless inputs.fetch("key").include?("benchmark/AndroidManifest.xml")
raise "Skip cache uploads for documentation edits" unless inputs.fetch("key").include?("!**/*.md")
raise "Keep Android caches separate" unless prefix == "bazel-disk-android-v1-" &&
  inputs.fetch("key").start_with?(prefix) && save.dig("with", "key") == "${{ steps.restore.outputs.cache-primary-key }}"

push_to_main = "github.event_name == 'push' && github.ref == 'refs/heads/main'"
raise "Save each new, bounded cache from main" unless
  trim.fetch("if").include?(push_to_main) && trim["if"].include?("steps.restore.outputs.cache-hit != 'true'") &&
  !trim["run"].include?("check-bazel-branch-head.sh") &&
  trim["run"].include?('check-bazel-disk-cache-size.sh "$RUNNER_TEMP/bazel-android" 3145728') &&
  save["if"] == "steps.trim.outputs.save == 'true'"
raise "Only the snapshot suites, the build data and the cache cleanup should wait on another CI job" unless
  ci.select { |_, job| job.key?("needs") }.keys.sort == %w[android-build-data android-screenshot-test bazel-ios-build-data bazel-ios-snapshot-test gradle-cache-cleanup]

raise "Keep deletion permissions off the Android build" if android_job.fetch("permissions", {}).value?("write")
receipt = android_checks.find { |step| step.dig("with", "name") == 'android-cache-key-${{ github.run_attempt }}' }
raise "Only share the key saved by this attempt" unless
  trim.dig("env", "CACHE_KEY") == save.dig("with", "key") &&
  trim["run"].include?('echo "$CACHE_KEY" > "$RUNNER_TEMP/android-cache-key"') &&
  receipt.fetch("if") == "steps.save.outcome == 'success'" &&
  receipt.dig("with", "path") == "${{ runner.temp }}/android-cache-key" &&
  android_checks.index(receipt) > android_checks.index(save)

workflow = YAML.load_file(File.expand_path("../../.github/workflows/bazel-dependency-updates.yml", __dir__))
trigger = workflow.fetch("on") { workflow.fetch(true) }.fetch("workflow_run")
raise "Only follow CI on main and Renovate branches" unless
  trigger == { "workflows" => ["CI"], "types" => ["completed"], "branches" => %w[main renovate/**] }

maintenance = workflow.fetch("jobs")
cleanup = maintenance.fetch("bazel-android-cache-cleanup")
selector = maintenance.fetch("check-renovate")
[cleanup, selector].each do |job|
  condition = job.fetch("if")
  raise "Ignore forks, cancellations and runs awaiting approval" unless
    condition.include?("head_repository.full_name == github.repository") &&
    condition.include?("(github.event.workflow_run.conclusion == 'success' || github.event.workflow_run.conclusion == 'failure')")
end
raise "Delete caches only for main pushes" unless cleanup.dig("permissions", "actions") == "write" &&
  cleanup["if"].include?("event == 'push'") && cleanup["if"].include?("head_branch == 'main'")
download = cleanup["steps"].find { |step| step["uses"]&.start_with?("actions/download-artifact@") }
raise "Only read the triggering attempt's key" unless
  download.dig("with", "run-id") == "${{ github.event.workflow_run.id }}" &&
  download.dig("with", "pattern") == 'android-cache-key-${{ github.event.workflow_run.run_attempt }}'
prune = cleanup["steps"].fetch(position(cleanup["steps"], "delete-old-caches.sh #{prefix} "))
raise "Replace the old cache also when main has moved" if prune["run"].include?("check-bazel-branch-head.sh")
raise "Keep the cache of this run" unless prune["run"].include?('$(cat "$key_file")')

raise "Only check Renovate PRs" unless selector["if"].include?("event == 'pull_request'") &&
  selector["if"].include?("startsWith(github.event.workflow_run.head_branch, 'renovate/')")
generators = { "bazel-pins-update" => "shared", "bazel-android-lock-update" => "android" }
generators.each do |name, output|
  job = maintenance.fetch(name)
  checkout = job.fetch("steps").first.fetch("with")
  raise "Only generate #{output} pins for the requested revision" unless
    selector.dig("outputs", output) == "${{ steps.pins.outputs.#{output} }}" &&
    job["needs"] == "check-renovate" && job["if"] == "needs.check-renovate.outputs.#{output} == 'true'" &&
    job["permissions"] == { "contents" => "read" } && checkout["persist-credentials"] == false &&
    checkout["ref"] == "${{ github.event.workflow_run.head_sha }}"
end
lock_job = maintenance.fetch("bazel-android-lock-update")
lock_steps = lock_job.fetch("steps")
upload = artifact_position(lock_steps, "android-maven-lock", "bazel/android/app/maven_lock.json", days: 1)
raise "Only upload changed locks from Linux" unless lock_job["runs-on"] == "ubuntu-latest" &&
  position(lock_steps, ":app:bazelAndroidAppModel") < upload &&
  lock_steps[upload]["if"] == "steps.lock.outputs.changed == 'true'" &&
  lock_job.dig("outputs", "changed") == "${{ steps.lock.outputs.changed }}"
# A PR opened before this workflow landed has only the original Android check.
repair = lock_steps.fetch(position(lock_steps, ":app:bazelAndroidAppModel")).fetch("run")
generate = 'python3 -B "$tools/generate_android_app.py"'
raise "Generate the Android lock the same way before and after CI" unless
  repair.start_with?(locks["steps"].fetch(position(locks["steps"], ":app:bazelAndroidAppModel"))["run"])
raise "Regenerate and verify with the PR's published rules" unless
  repair.include?("bazel/tools/app_rules.py") &&
  repair.lines.map(&:strip).grep(/generate_android_app/) == [generate, "#{generate} --check --report"]
commit = maintenance.fetch("bazel-pins-commit")
raise "Keep the push token separate from generation" unless commit["needs"].sort == generators.keys.sort &&
  commit["if"].include?("!cancelled() && !failure()") &&
  commit["if"].include?("needs.bazel-pins-update.result == 'success'") &&
  commit["if"].include?("needs.bazel-android-lock-update.outputs.changed == 'true'") &&
  maintenance.select { |_, job| job.to_s.include?("GH_COMMIT_PAT") }.keys == ["bazel-pins-commit"]
steps = commit.fetch("steps")
token_checkout = steps.index { |step| step.dig("with", "token") }
raise "Validate the Android lock before checking out with the push token" unless
  position(steps, 'check-bazel-pins-artifact.sh "$RUNNER_TEMP/android-maven-lock" android') < token_checkout &&
  steps[position(steps, "git push")]["run"].include?("bazel/android/app/maven_lock.json")
raise "Validate the pins with trusted scripts before pushing" unless
  !steps.first.fetch("with").key?("ref") && position(steps, "check-bazel-pins-artifact.sh") < position(steps, "git push") &&
  steps.fetch(position(steps, "git push"))["run"].include?("../scripts/ci/check-bazel-branch-head.sh") &&
  steps.fetch(position(steps, "git push"))["run"].include?("../scripts/ci/current-renovate-pr.sh")

{ "android-screenshot-test" => "android", "bazel-ios-snapshot-test" => "ios" }.each do |name, platform|
  job = ci.fetch(name)
  raise "Wrong snapshot selection for #{name}" unless job["needs"] == "snapshot-changes" &&
    job["if"] == "needs.snapshot-changes.outputs.#{platform} == 'true'"
end

screenshot_steps = ci.fetch("android-screenshot-test").fetch("steps")
gate = position(screenshot_steps, "check-renovate-screenshots.sh")
raise "Only stop Renovate updates that change screenshots" unless screenshot_steps[gate]["if"] ==
  "steps.check-diffs.outputs.has_diffs == 'true' && github.event.pull_request.user.login == 'renovate[bot]'"
report = screenshot_steps.index { |step| step["uses"]&.start_with?("peter-evans/create-or-update-comment@") }
raise "Post the screenshot report before stopping the update" unless report && report < gate &&
  position(screenshot_steps, "git checkout -f") < gate

renovate = JSON.parse(File.read(File.expand_path("../../.github/renovate.json", __dir__)))
automatic = renovate.fetch("packageRules").select { |rule| rule["automerge"] }
raise "Automatic merges need a release date" unless automatic.any? &&
  automatic.all? { |rule| rule["minimumReleaseAgeBehaviour"] == "timestamp-required" }
manual = renovate["packageRules"].select { |rule| rule["automerge"] == false }
raise "Updates that a person merges need no release date" unless manual.any? &&
  manual.all? { |rule| rule["minimumReleaseAgeBehaviour"] == "timestamp-optional" }
uploads = screenshot_steps.select { |step| step["uses"]&.start_with?("actions/upload-artifact@") }
raise "Let a re-run replace the screenshot artifacts" unless uploads.any? && uploads.all? { |step| step.dig("with", "overwrite") }

%w[weekly-dev-build-ios beta-release release-ios].zip(%w[dev beta release]).each do |workflow, channel|
  job = workflow == "beta-release" ? "build-ios" : "build"
  steps = jobs(workflow).fetch(job).fetch("steps")
  resolve = position(steps, "resolve_ios_packages.py")
  save = steps.index { |step| step["uses"]&.start_with?("actions/cache/save@") }
  sign = position(steps, "fastlane ios build_ipa")
  raise "#{workflow} must resolve before caching and signing" unless save && resolve < save && save < sign
  raise "#{workflow} needs a package time limit" unless steps[resolve]["timeout-minutes"] == 14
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

  apk = artifact_position(steps, "android-#{channel}-apk", "app/build/outputs/apk/release/app-release.apk")
  raise "#{workflow} must save the validated APK before Sentry" unless build < apk && apk < upload
end

profiles = jobs("baseline-profile")
record = profiles.fetch("record")
raise "Record the benchmark builds when unrelated jobs are skipped" unless record["needs"] == "compare" && record["if"] ==
  "${{ !cancelled() && needs.compare.result == 'success' && github.ref == 'refs/heads/main' && startsWith(inputs.mode, 'benchmark-apk') }}"
raise "Give the device check three hours" unless profiles.fetch("device_check")["timeout-minutes"] == 180
raise "Let a manual profile update close the failure issue" unless profiles.fetch("report")["if"] ==
  "${{ always() && github.ref == 'refs/heads/main' && (github.event_name == 'schedule' || inputs.mode == 'generate') }}"
raise "Report benchmarks that were cancelled" unless
  Array(jobs("benchmark-trends").fetch("report")["needs"]).sort == %w[journeys record startup]

nightly = jobs("nightly")
bazel_ui = nightly.fetch("bazel-ios-ui-test")
raise "Bazel UI tests must finish within 90 minutes" unless bazel_ui["timeout-minutes"] == 90
ui_steps = bazel_ui.fetch("steps")
profiles = ui_steps.find { |step| step.dig("with", "name") == "bazel-ui-profiles" }
raise "Keep both Bazel UI profiles after failures" unless profiles &&
  profiles["if"] == '${{ !cancelled() }}' && profiles.dig("with", "path") == '${{ runner.temp }}/bazel-ui-*.profile.gz'
%w[build test].each do |phase|
  command = ui_steps.fetch(position(ui_steps, "measure #{phase}")).fetch("run")
  raise "Missing Bazel UI #{phase} profile" unless command.include?(%Q(--profile="$RUNNER_TEMP/bazel-ui-#{phase}.profile.gz"))
end
ui_test = ui_steps.fetch(position(ui_steps, "measure test")).fetch("run").split
raise "Bazel must run the full UI target once" unless ui_test.include?("//ios:tvmaniacUITests") &&
  ui_test.grep(/\A--flaky_test_attempts=/) == ["--flaky_test_attempts=1"]
raise "Xcode must retry only failed tests once" unless ui_test.grep(/\A--test_arg=/) ==
  %w[-retry-tests-on-failure -test-iterations 2].map { |arg| "--test_arg=--xcodebuild_args=#{arg}" }

%w[ios-ui-test bazel-ios-ui-test ios-snapshot-test].each do |name|
  steps = nightly.fetch(name).fetch("steps")
  report = steps.fetch(position(steps, "ios_ui_results.py"))
  raise "Report retries even when #{name} fails" unless report["if"] == '${{ !cancelled() }}' &&
    report["run"].include?("GITHUB_STEP_SUMMARY")
end

gradle_ui = nightly.fetch("ios-ui-test").fetch("steps")
summary = position(gradle_ui, "ios_ui_results.py")
log = position(gradle_ui, "simctl spawn booted log show")
raise "Keep simulator logs on failures and retries" unless summary < log &&
  gradle_ui[summary]["id"] == "ui-results" &&
  gradle_ui[log]["if"] == "${{ !cancelled() && (failure() || steps.ui-results.outputs.retries != '0') }}"

producer = nightly.fetch("build-ios").fetch("steps")
position(producer, "build_tvmaniac snapshots:true")
shared = producer.any? do |step|
  step["uses"]&.start_with?("actions/upload-artifact@") &&
    step.dig("with", "name") == "ios-build-products" && step.dig("with", "path") == "ios-build-products.tar"
end
raise "The shared iOS build products are missing" unless shared
timings = producer.fetch(position(producer, "xcode-build-times.py"))
upload = producer.find { |step| step.dig("with", "name") == "xcode-build-times" }
raise "Publish only the Xcode timing summary" unless upload &&
  upload.dig("with", "path") == '${{ runner.temp }}/xcode-build-times.json' &&
  upload.dig("with", "retention-days") == 7 && timings["run"].include?("GITHUB_STEP_SUMMARY")
framework_profile = producer.find { |step| step.dig("with", "name") == "ios-test-framework-profile" }
raise "Keep the Gradle profile for the shared iOS build" unless framework_profile &&
  framework_profile.dig("with", "path") == "build/reports/profile/" &&
  framework_profile.dig("with", "retention-days") == 7
[timings, upload, framework_profile].each do |step|
  raise "Timing collection must be optional" unless step["continue-on-error"] &&
    step["if"] == '${{ !cancelled() }}' && step["timeout-minutes"]
end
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

size_queue = nightly.fetch("ios-framework-size").fetch("concurrency")
raise "Queue framework size runs separately from profiling" unless size_queue == {
  "group" => "metrics-ios-framework-size", "cancel-in-progress" => false, "queue" => "max"
}

pipelines = {
  "beta-release" => ["beta", %w[deploy-play-beta deploy-firebase distribute-testflight]],
  "release-android" => ["release", %w[deploy-play-store deploy-firebase github-release]],
  "release-ios" => ["release", %w[distribute-testflight submit-app-store]],
  "weekly-dev-build-android" => ["dev", %w[deploy-play-store deploy-firebase]],
  "weekly-dev-build-ios" => ["dev", %w[distribute-testflight]],
}
pipelines.each do |workflow, (channel, consumers)|
  pipeline = jobs(workflow)
  changelog = pipeline.fetch("changelog") { raise "#{workflow} needs a standalone Generate Changelog job" }
  raise "Unclear changelog name in #{workflow}" unless changelog["name"] == "Generate Changelog"
  steps = changelog.fetch("steps")
  checkout = steps.index { |step| step["uses"]&.start_with?("actions/checkout@") && step.dig("with", "fetch-depth") == 0 }
  generate = steps.index { |step| step["uses"] == "./.github/actions/generate-changelog" }
  raise "#{workflow} needs full history before generating notes" unless checkout && generate && checkout < generate
  raise "Wrong notes for #{workflow}" unless steps[generate].dig("with", "channel") == channel

  if channel == "dev"
    unless changelog["needs"] == "check" && changelog["if"] == "needs.check.outputs.should_run == 'true'"
      raise "#{workflow} must skip notes and builds when no commits changed"
    end
    unless steps[generate].dig("with", "previous-sha") == "${{ needs.check.outputs.last_sha }}"
      raise "#{workflow} must start the notes at the last successful build"
    end
    raise "#{workflow} must report failed notes" unless pipeline.dig("report", "needs").include?("changelog")
  end

  builds = channel == "beta" ? %w[build-android build-ios] : %w[build]
  builds.each do |name|
    raise "#{workflow} must generate notes before #{name}" unless Array(pipeline.fetch(name)["needs"]).include?("changelog")
    steps = pipeline.fetch(name).fetch("steps")
    download = steps.index { |step| step["uses"] == "./.github/actions/download-release-notes" }
    build = position(steps, name == "build-ios" || workflow.end_with?("ios") ? "fastlane ios build_ipa" : "build-android-release.sh")
    raise "#{workflow} must put the Whats-New lines in the app of #{name}" unless
      download && download < build && !steps[download].key?("if")
  end

  consumers.each do |name|
    steps = pipeline.fetch(name).fetch("steps")
    download = steps.index { |step| step["uses"] == "./.github/actions/download-release-notes" }
    publish = position(steps, name == "github-release" ? "gh release create" : "bundle exec fastlane")
    raise "#{workflow} must download notes before #{name}" unless download && download < publish
  end
end

action = File.expand_path("../../.github/actions/generate-changelog/action.yml", __dir__)
artifact_position(YAML.load_file(action).dig("runs", "steps"), "changelog", "build/release-notes", days: 35)
generate_notes = YAML.load_file(action).dig("runs", "steps")
notes_script = generate_notes.fetch(position(generate_notes, "write-release-notes.rb"))["run"]
raise "Collect the Whats-New lines from the commits of the changelog" unless
  notes_script.match?(/^git cliff "\$range" --context .*\| ruby scripts\/ci\/write-whats-new\.rb$/)

beta = jobs("beta-release")
raise "A beta preview must always generate notes" if beta.fetch("changelog").key?("if")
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

snapshot_steps = nightly.fetch("ios-snapshot-test").fetch("steps")
retries = snapshot_steps.fetch(position(snapshot_steps, "ios_ui_results.py"))
raise "Read the retries from the snapshot results" unless retries["run"].include?("fastlane/test_output/Snapshots.xcresult") &&
  position(snapshot_steps, "snapshot_tests prebuilt:true") < snapshot_steps.index(retries)
raise "Report the restored caches with the Xcode timings" unless timings["env"] == {
  "COMPILATION_CACHE" => "${{ steps.compilation-cache.outputs.cache-matched-key }}",
  "SWIFT_PACKAGE_CACHE" => "${{ steps.setup.outputs.spm-cache-hit }}"
} && producer.any? { |step| step["id"] == "setup" && step["uses"] == "./.github/actions/setup-ios" } &&
  producer.any? { |step| step["id"] == "compilation-cache" }
raise "Refresh the metrics site once, after Nightly" if nightly.values.any? do |job|
  (job["steps"] || []).any? { |step| step["run"].to_s.include?("start-metrics-site.sh") }
end

swift = YAML.load_file(File.expand_path("../../.github/workflows/bazel-ios-swift-benchmark.yml", __dir__))
schedule = swift.fetch("on") { swift.fetch(true) }.fetch("schedule").map { |entry| entry["cron"] }
raise "Run the Swift benchmark once a week" unless schedule.one? && schedule.first.match?(/ \d\z/)
swift_report = swift["jobs"].fetch("report")
raise "Report a failed Swift benchmark" unless swift_report["needs"].sort == %w[benchmark compare] &&
  swift_report["if"] == "${{ always() && github.event_name == 'schedule' }}" &&
  swift_report.dig("permissions", "issues") == "write" && swift_report["steps"].any? do |step|
    step["uses"] == "./.github/actions/report-scheduled-run" && step.dig("with", "needs") == "${{ toJSON(needs) }}"
  end

measure = jobs("build-times").fetch("measure")
timed = measure["steps"].fetch(position(measure["steps"], "measure-build-times.sh"))
collect = measure["steps"].find { |step| step.dig("env", "COLLECT") }
raise "Stop the measurement before the job ends, and keep the finished scenarios" unless
  timed["timeout-minutes"] + 30 <= measure["timeout-minutes"] &&
  collect && collect["if"] == "${{ !cancelled() && steps.measure.outcome == 'failure' }}" &&
  collect["env"].except("COLLECT") == timed["env"] &&
  measure["steps"].index(collect) < position(measure["steps"], "gradle-profiler-csv.py")

ci_permissions = YAML.load_file(File.expand_path("../../.github/workflows/ci.yml", __dir__))["permissions"]
raise "Give CI jobs read access by default" unless ci_permissions == { "contents" => "read" }
raise "Only these CI jobs can write" unless
  ci.select { |_, job| job.fetch("permissions", {}).value?("write") }.keys.sort == %w[android-build-data android-screenshot-test bazel-ios-build-data gradle-cache-cleanup]
gradle_cleanup = ci.fetch("gradle-cache-cleanup")
raise "Delete old Gradle caches on main, after linux-test has saved the new ones" unless gradle_cleanup["needs"] == "linux-test" &&
  gradle_cleanup["if"] == "${{ !cancelled() && github.event_name == 'push' && github.ref == 'refs/heads/main' }}" &&
  gradle_cleanup["permissions"] == { "contents" => "read", "actions" => "write" }
position(gradle_cleanup["steps"], "delete-old-gradle-caches.sh")
{
  "android-build-data" => ["build-android", "android-release-outputs", %w[record-r8-scores.sh record-android-size.sh]],
  "bazel-ios-build-data" => ["bazel-build-ios", "bazel-build-events", ["bazel-ios-build.sh record", "delete-old-caches.sh bazel-disk-ios-"]]
}.each do |name, (producer, artifact, commands)|
  job = ci.fetch(name)
  raise "Run #{name} only on main, after #{producer}" unless job["needs"] == producer &&
    job["if"] == "github.event_name == 'push' && github.ref == 'refs/heads/main'"
  artifact_name = ->(step, action) { step["uses"]&.start_with?("actions/#{action}@") && step.dig("with", "name") == artifact }
  raise "#{name} must read the files of #{producer}" unless
    ci.fetch(producer)["steps"].any? { |step| artifact_name.call(step, "upload-artifact") } &&
    job["steps"].any? { |step| artifact_name.call(step, "download-artifact") }
  commands.each { |command| position(job["steps"], command) }
end

android_release = YAML.load_file(File.expand_path("../../.github/workflows/release-android.yml", __dir__))
raise "Only the job that creates the GitHub release can write" unless
  android_release["permissions"] == { "contents" => "read" } &&
  android_release["jobs"].select { |_, job| job.fetch("permissions", {}).value?("write") }.transform_values { |job| job["permissions"] } ==
    { "github-release" => { "contents" => "write" } }

files = Dir[File.expand_path("../../.github/{workflows,actions}/**/*.yml", __dir__)]
unpinned = files.flat_map { |file| File.read(file).scan(/uses: +(\S+)/).flatten }.uniq.reject do |action|
  action.start_with?("actions/", "./") || action.match?(/@(\h{40}|sha256:\h{64})\z/)
end
raise "Pin these actions to a commit: #{unpinned.join(", ")}" if unpinned.any?

files.grep(/workflows/).each do |file|
  YAML.load_file(file, aliases: true)["jobs"].each do |name, job|
    raise "Give #{name} in #{File.basename(file)} a time limit" unless job["uses"] || job["timeout-minutes"]
  end
end

setup = YAML.load_file(File.expand_path("../../.github/actions/setup-ios/action.yml", __dir__)).dig("runs", "steps")
packages = setup.select { |step| step.dig("with", "path") == "${{ inputs.spm-cache-path }}" }
raise "Restore Swift packages in every build" unless
  packages.map { |step| step["uses"] } == ["actions/cache/restore@v6"] &&
  packages.first["if"] == "inputs.build-tools == 'true' && inputs.framework-only != 'true'"
writers = Dir[File.expand_path("../../.github/workflows/*.yml", __dir__)].sort.select do |file|
  YAML.load_file(file, aliases: true)["jobs"].values.flat_map { |job| job["steps"] || [] }.any? do |step|
    step["uses"]&.match?(%r{\Aactions/cache(/save)?@}) && step.dig("with", "path").to_s.include?("SourcePackages")
  end
end
raise "Let only the archive builds save Swift packages" unless
  writers.map { |file| File.basename(file, ".yml") } == %w[beta-release release-ios weekly-dev-build-ios]
gradle_writers = Dir[File.expand_path("../../.github/workflows/*.yml", __dir__)].sort.flat_map do |file|
  YAML.load_file(file, aliases: true)["jobs"].select do |_, job|
    (job["steps"] || []).any? { |step| !["true", nil].include?(step.dig("with", "gradle-cache-read-only")&.to_s) }
  end.keys
end
raise "The Gradle cache cleanup keeps one cache of each kind, so let one job for each system save them" unless
  gradle_writers == %w[linux-test build-ios]
raise "Build the emulator instead of storing it" if jobs("nightly").values.any? do |job|
  (job["steps"] || []).any? { |step| step.dig("with", "path").to_s.include?(".android/avd") }
end

%w[beta-release weekly-dev-build-android weekly-dev-build-ios].each do |name|
  workflow = YAML.load_file(File.expand_path("../../.github/workflows/#{name}.yml", __dir__))
  raise "#{name} must wait for other store builds" unless workflow["concurrency"] == {
    "group" => "store-builds", "cancel-in-progress" => false, "queue" => "max"
  }
end
