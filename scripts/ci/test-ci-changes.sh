#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/ci-changes.sh"
fail=0

# List just the outputs expected to be true. Also check that the rest are explicitly false.
expect() {
  local name=$1 enabled=$2 files=$3 key want='' got
  for key in snapshot-test bazel bazel-scripts bazel-benchmark bazel-metrics bazel-tools bazel-rules bazel-module; do
    if [[ " $enabled " == *" $key "* ]]; then
      want+="$key=true "
    else
      want+="$key=false "
    fi
  done
  got="$(printf '%b' "$files" | bash "$script" | tr '\n' ' ')"
  if [ "$got" = "$want" ]; then
    echo "PASS $name"
  else
    echo "FAIL $name: want '$want', got '$got'"
    fail=1
  fi
}

all_tests="bazel-scripts bazel-benchmark bazel-metrics bazel-tools bazel-rules"
expect "runs nothing for docs only" "" 'docs/setup.md\nREADME.md'
expect "runs nothing for the Android app only" "" 'app/src/main/Foo.kt\nfeatures/home/ui/src/Foo.kt'
expect "runs the snapshot tests for a Swift change" "snapshot-test bazel" 'ios/ios/App.swift'
expect "skips the snapshot tests for a Markdown file under ios" "" 'ios/README.md'
expect "runs the snapshot tests for the Fastfile" "snapshot-test" 'fastlane/Fastfile'
expect "runs the snapshot tests for the Gemfile lock" "snapshot-test" 'Gemfile.lock'
expect "runs the snapshot tests for the Bazel simulator boot script" "snapshot-test bazel" 'scripts/ci/boot-test-simulator.sh'
expect "runs the Bazel snapshot tests for their runner script" "snapshot-test bazel bazel-scripts" 'scripts/ci/run-bazel-snapshot-tests.sh'
expect "runs the Bazel snapshot tests for the script that waits for their bundle" "snapshot-test bazel bazel-scripts" 'scripts/ci/wait-for-artifact.sh'
expect "runs everything for a change to ci.yml" "snapshot-test bazel $all_tests" '.github/workflows/ci.yml'
expect "runs the Bazel jobs for shared Kotlin sources" "bazel" 'data/shows/implementation/src/commonMain/Foo.kt'
expect "runs the Bazel jobs for a nested BUILD file" "bazel" 'core/util/BUILD.bazel'
expect "runs the Bazel jobs for a Bazel script" "bazel bazel-scripts" 'scripts/ci/check-bazel-disk-cache-size.sh'
expect "runs the Bazel jobs for the framework header script" "bazel bazel-scripts" 'scripts/ci/copy-framework-headers.sh'
expect "runs the Bazel jobs for the build data script" "bazel bazel-metrics" 'scripts/metrics/bazel-build-data.py'
expect "runs the Bazel jobs for the script that adds an entry" "bazel bazel-metrics" 'scripts/metrics/append.py'
expect "runs only the metrics tests for another metrics script" "bazel-metrics" 'scripts/metrics/r8-scores.py'
expect "runs the Bazel jobs for the version catalog" "bazel bazel-tools" 'gradle/libs.versions.toml'
expect "skips the Bazel jobs for an unrelated script" "" 'scripts/ci/enable-kvm.sh'
expect "skips the Bazel jobs for the Android app sources" "" 'app/src/main/Foo.kt\nsite/assets/models.js'
expect "runs the Bazel rule tests for a macro change" "bazel bazel-rules" 'bazel/rules/kmp/defs.bzl'
expect "runs the Bazel rule tests for the Bazel module file" "bazel bazel-tools bazel-rules bazel-module" 'MODULE.bazel'
expect "runs the Bazel tool tests for the Kotlin upgrade script" "bazel bazel-tools" 'scripts/update-bazel-kotlin.sh'
expect "runs the Bazel tool tests for the Gradle wrapper" "bazel-tools" 'gradle/wrapper/gradle-wrapper.properties'
expect "runs the Bazel tool tests for the BUILD file generator" "bazel bazel-tools" 'bazel/tools/generate_build_files.py'
expect "runs the Bazel rule tests for a change to the change filter" "bazel $all_tests" 'scripts/ci/ci-changes.sh'
expect "runs the Bazel rule tests for the KSP classpath check" "bazel bazel-rules" 'scripts/ci/check-bazel-ksp-headers.sh'
expect "runs the Bazel rule tests for the Xcode description" "bazel bazel-rules" 'scripts/ci/write-bazel-xcode-config.sh'
expect "runs the Bazel jobs for a Swift package change" "snapshot-test bazel" 'ios/Packages/Home/Sources/Home/HomeView.swift'
expect "runs the Bazel jobs for a package manifest" "snapshot-test bazel" 'ios/Packages/TraktAuthKit/Package.swift'
expect "runs the Bazel jobs for the Swift package pins" "bazel bazel-tools bazel-rules" 'bazel/spm/Package.resolved'
expect "runs the Bazel rule tests for a Swift macro change" "bazel bazel-rules" 'bazel/rules/swift/defs.bzl'
expect "runs the Bazel jobs for the Swift BUILD file generator" "bazel bazel-tools" 'bazel/tools/generate_swift_build_files.py'
expect "runs the Bazel jobs for the pins artifact check" "bazel bazel-scripts" 'scripts/ci/check-bazel-pins-artifact.sh'
expect "runs the Bazel jobs for the Swift package BUILD file" "snapshot-test bazel" 'ios/Packages/Home/BUILD.bazel'
expect "runs the Bazel rule tests for the iOS framework imports" "snapshot-test bazel bazel-rules" 'ios/BUILD.bazel'
expect "runs the Bazel rule tests for a change to the push filter" "bazel $all_tests" 'scripts/ci/ci-push-changes.sh'
expect "marks a Bazel version change" "bazel bazel-tools bazel-rules bazel-module" '.bazelversion'
expect "marks a Bazel module change next to its lock" "bazel bazel-tools bazel-rules bazel-module" 'MODULE.bazel\nMODULE.bazel.lock'
expect "skips the Bazel module mark for the lock alone" "bazel bazel-tools bazel-rules" 'MODULE.bazel.lock'
expect "skips the Bazel module mark for a generated module include" "bazel bazel-tools bazel-rules" 'bazel/generated.MODULE.bazel'
expect "runs nothing for an empty diff" "" ''
expect "runs all suites for change filter tests" "bazel $all_tests" 'scripts/ci/test-ci-changes.sh'
expect "runs all suites for push filter tests" "bazel $all_tests" 'scripts/ci/test-ci-push-changes.sh'
expect "runs only generator and rule tests for shared conventions" "bazel bazel-tools bazel-rules" 'bazel/rules/kmp/conventions.bzl'
expect "checks compiler plugin targets against the generator" "bazel bazel-tools bazel-rules" 'bazel/rules/plugins/BUILD.bazel'
expect "checks the plugin flags the generator reads" "bazel bazel-tools bazel-rules" 'bazel/rules/kmp/kmp_module.bzl'
expect "runs rules for a fixture change" "bazel bazel-rules" 'bazel/rules/tests/fixtures/plain/app/src/commonMain/App.kt'
expect "runs tool tests for generator test data" "bazel bazel-tools" 'bazel/tools/testdata/defaults/model.json'
expect "runs tool tests for Gradle setup" "bazel-tools" '.github/actions/setup-gradle/action.yml'
expect "tests the Xcode script on macOS" "bazel bazel-rules" 'scripts/ci/test-write-bazel-xcode-config.sh'
expect "runs the cache tests when a test changes" "bazel bazel-scripts" 'scripts/ci/test-delete-old-caches.sh'
expect "runs metrics tests when a test changes" "bazel-metrics" 'scripts/metrics/test_scheduled_runs.py'
expect "tests the benchmark script" "bazel bazel-benchmark" 'scripts/ci/bazel-ios-benchmark.sh'
expect "runs benchmark tests when a test changes" "bazel bazel-benchmark" 'scripts/ci/test-bazel-ios-swift-benchmark.sh'
expect "checks the benchmark edits to Swift" "snapshot-test bazel bazel-benchmark" 'ios/Packages/Settings/Sources/Settings/SettingsView.swift'
expect "checks the benchmark edits to Kotlin" "bazel bazel-benchmark" 'data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager.kt'
expect "runs all affected suites for a mixed change" "bazel bazel-scripts bazel-tools bazel-rules" 'scripts/ci/check-bazel-pins-artifact.sh\nbazel/tools/generate_build_files.py\nbazel/rules/swift/defs.bzl'

exit $fail
