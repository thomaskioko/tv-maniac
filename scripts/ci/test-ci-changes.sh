#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/ci-changes.sh"
fail=0

# List just the outputs expected to be true. Also check that the rest are explicitly false.
expect() {
  local name=$1 enabled=$2 files=$3 key want='' got
  for key in snapshot-test bazel bazel-scripts bazel-benchmark bazel-metrics bazel-config bazel-xcode bazel-module bazel-android; do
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

all_tests="bazel-scripts bazel-benchmark bazel-metrics bazel-config bazel-xcode bazel-android"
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
expect "runs the Bazel jobs for the version catalog" "bazel bazel-android" 'gradle/libs.versions.toml'
expect "skips the Bazel jobs for an unrelated script" "" 'scripts/ci/enable-kvm.sh'
expect "skips the Bazel jobs for the Android app sources" "" 'app/src/main/Foo.kt\nsite/assets/models.js'
expect "checks the app for a macro change" "snapshot-test bazel" 'bazel/rules/kmp/defs.bzl'
expect "checks the app for the Bazel module file" "snapshot-test bazel bazel-config bazel-module bazel-android" 'MODULE.bazel'
expect "checks the app for the Kotlin upgrade script" "bazel bazel-config" 'scripts/update-bazel-kotlin.sh'
expect "checks generated files for a Gradle wrapper change" "bazel bazel-android" 'gradle/wrapper/gradle-wrapper.properties'
expect "checks the app for the BUILD file generator" "snapshot-test bazel bazel-config" 'bazel/tools/generate_build_files.py'
expect "checks the app for a change to the change filter" "bazel $all_tests" 'scripts/ci/ci-changes.sh'
expect "checks the app for the Xcode description" "bazel bazel-xcode" 'scripts/ci/write-bazel-xcode-config.sh'
expect "runs the Bazel jobs for a Swift package change" "snapshot-test bazel" 'ios/Packages/Home/Sources/Home/HomeView.swift'
expect "runs the Bazel jobs for a package manifest" "snapshot-test bazel" 'ios/Packages/TraktAuthKit/Package.swift'
expect "runs the Bazel jobs for the Swift package pins" "bazel bazel-config" 'bazel/spm/Package.resolved'
expect "checks the app for a Swift macro change" "snapshot-test bazel" 'bazel/rules/swift/defs.bzl'
expect "runs the Bazel jobs for the Swift BUILD file generator" "snapshot-test bazel bazel-config" 'bazel/tools/generate_swift_build_files.py'
expect "runs the Bazel jobs for the pins artifact check" "bazel bazel-scripts" 'scripts/ci/check-bazel-pins-artifact.sh'
expect "runs the Bazel jobs for the Swift package BUILD file" "snapshot-test bazel" 'ios/Packages/Home/BUILD.bazel'
expect "checks the app for the iOS framework imports" "snapshot-test bazel" 'ios/BUILD.bazel'
expect "checks the app for a change to the push filter" "bazel $all_tests" 'scripts/ci/ci-push-changes.sh'
expect "marks a Bazel version change" "bazel bazel-config bazel-module bazel-android" '.bazelversion'
expect "marks a Bazel module change next to its lock" "snapshot-test bazel bazel-config bazel-module bazel-android" 'MODULE.bazel\nMODULE.bazel.lock'
expect "skips the Bazel module mark for the lock alone" "bazel bazel-config bazel-android" 'MODULE.bazel.lock'
expect "skips the Bazel module mark for a generated module include" "bazel bazel-config bazel-android" 'bazel/generated.MODULE.bazel'
expect "runs nothing for an empty diff" "" ''
expect "runs all suites for change filter tests" "bazel $all_tests" 'scripts/ci/test-ci-changes.sh'
expect "runs all suites for push filter tests" "bazel $all_tests" 'scripts/ci/test-ci-push-changes.sh'
expect "checks compiler plugin targets against the generator" "snapshot-test bazel bazel-android" 'bazel/rules/plugins/BUILD.bazel'
expect "checks generated files for a Gradle setup change" "bazel bazel-android" '.github/actions/setup-gradle/action.yml'
expect "tests the Xcode script on macOS" "bazel bazel-xcode" 'scripts/ci/test-write-bazel-xcode-config.sh'
expect "runs the cache tests when a test changes" "bazel bazel-scripts" 'scripts/ci/test-delete-old-caches.sh'
expect "runs metrics tests when a test changes" "bazel-metrics" 'scripts/metrics/test_scheduled_runs.py'
expect "tests the benchmark script" "bazel bazel-benchmark" 'scripts/ci/bazel-ios-benchmark.sh'
expect "runs benchmark tests when a test changes" "bazel bazel-benchmark" 'scripts/ci/test-bazel-ios-swift-benchmark.sh'
expect "checks the benchmark edits to Swift" "snapshot-test bazel bazel-benchmark" 'ios/Packages/Settings/Sources/Settings/SettingsView.swift'
expect "checks the benchmark edits to Kotlin" "bazel bazel-benchmark" 'data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager.kt'
expect "runs all affected suites for a mixed change" "snapshot-test bazel bazel-scripts bazel-config" 'scripts/ci/check-bazel-pins-artifact.sh\nbazel/tools/generate_build_files.py\nbazel/rules/swift/defs.bzl'
expect "checks the app and snapshots for the generator settings" "snapshot-test bazel bazel-config bazel-android" 'bazel/app.json'

expect "checks the benchmark without running Apple builds" "bazel-android" 'benchmark/src/main/kotlin/Startup.kt'
expect "checks the profile manifest" "bazel-android" 'app/src/main/AndroidManifest.xml'
expect "checks both platforms for test tag changes" "bazel bazel-android" 'core/test-tags/src/commonMain/TestTags.kt'
expect "checks the Android Maven locks" "bazel bazel-android" 'bazel/android/app/maven_lock.json'
expect "checks the Android module include" "bazel bazel-android" 'bazel/android.MODULE.bazel'
expect "checks the benchmark lock" "bazel bazel-android" 'bazel/android_maven_lock.json'
expect "checks the Android integration script" "bazel-android" 'scripts/ci/check-android-profile.sh'
expect "skips Android documentation" "" 'bazel/android/README.md\nbenchmark/README.md'

exit $fail
