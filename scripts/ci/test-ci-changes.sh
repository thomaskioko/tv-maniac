#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/ci-changes.sh"
fail=0

# List just the outputs expected to be true. Also check that the rest are explicitly false.
expect() {
  local name=$1 enabled=$2 files=$3 status=${4:-M} key want='' got
  for key in snapshot-test bazel-ios bazel-scripts bazel-benchmark bazel-metrics bazel-build-files bazel-config bazel-xcode bazel-module bazel-android; do
    if [[ " $enabled " == *" $key "* ]]; then
      want+="$key=true "
    else
      want+="$key=false "
    fi
  done
  got="$(printf '%b\n' "$files" | awk -v status="$status" 'NF { print status "\t" $0 }' | bash "$script" | tr '\n' ' ')"
  if [ "$got" = "$want" ]; then
    echo "PASS $name"
  else
    echo "FAIL $name: want '$want', got '$got'"
    fail=1
  fi
}

all_tests="bazel-scripts bazel-benchmark bazel-metrics bazel-build-files bazel-config bazel-xcode bazel-android"
expect "runs nothing for docs only" "" 'docs/setup.md\nREADME.md'
expect "runs nothing for the Android app only" "" 'app/src/main/Foo.kt\nfeatures/home/ui/src/Foo.kt'
expect "runs the snapshot tests for a Swift change" "snapshot-test bazel-ios" 'ios/ios/App.swift'
expect "skips the snapshot tests for a Markdown file under ios" "" 'ios/README.md'
expect "runs the snapshot tests for the Fastfile" "snapshot-test" 'fastlane/Fastfile'
expect "runs the snapshot tests for the Gemfile lock" "snapshot-test" 'Gemfile.lock'
expect "runs the snapshot tests for the Bazel simulator boot script" "snapshot-test bazel-ios" 'scripts/ci/boot-test-simulator.sh'
expect "runs the Bazel snapshot tests for their runner script" "snapshot-test bazel-ios bazel-scripts" 'scripts/ci/run-bazel-snapshot-tests.sh'
expect "runs the Bazel snapshot tests for the script that waits for their bundle" "snapshot-test bazel-ios bazel-scripts" 'scripts/ci/wait-for-artifact.sh'
expect "runs everything for a change to ci.yml" "snapshot-test bazel-ios $all_tests" '.github/workflows/ci.yml'
expect "builds iOS for shared Kotlin sources" "bazel-ios" 'data/shows/implementation/src/commonMain/Foo.kt'
expect "builds iOS for a nested BUILD file" "bazel-ios bazel-build-files" 'core/util/BUILD.bazel'
expect "builds iOS for a Bazel script" "bazel-ios bazel-scripts" 'scripts/ci/check-bazel-disk-cache-size.sh'
expect "builds iOS for the framework header script" "bazel-ios bazel-scripts" 'scripts/ci/copy-framework-headers.sh'
expect "builds iOS for the build data script" "bazel-ios bazel-metrics" 'scripts/metrics/bazel-build-data.py'
expect "builds iOS for the script that adds an entry" "bazel-ios bazel-metrics" 'scripts/metrics/append.py'
expect "runs only the metrics tests for another metrics script" "bazel-metrics" 'scripts/metrics/r8-scores.py'
expect "builds iOS for the version catalog" "bazel-ios bazel-build-files bazel-android" 'gradle/libs.versions.toml'
expect "skips the Bazel jobs for an unrelated script" "" 'scripts/ci/enable-kvm.sh'
expect "skips the Bazel jobs for the Android app sources" "" 'app/src/main/Foo.kt\nsite/assets/models.js'
expect "checks the app for a macro change" "snapshot-test bazel-ios bazel-build-files" 'bazel/rules/kmp/defs.bzl'
expect "checks the app for the Bazel module file" "snapshot-test bazel-ios bazel-build-files bazel-config bazel-module bazel-android" 'MODULE.bazel'
expect "checks the app for the Kotlin upgrade script" "bazel-ios bazel-build-files bazel-config" 'scripts/update-bazel-kotlin.sh'
expect "checks generated files for a Gradle wrapper change" "bazel-ios bazel-build-files bazel-android" 'gradle/wrapper/gradle-wrapper.properties'
expect "checks the app for the BUILD file generator" "snapshot-test bazel-ios bazel-build-files bazel-config" 'bazel/tools/generate_build_files.py'
expect "checks the app for a change to the change filter" "bazel-ios $all_tests" 'scripts/ci/ci-changes.sh'
expect "checks the app for the Xcode description" "bazel-ios bazel-xcode" 'scripts/ci/write-bazel-xcode-config.sh'
expect "builds iOS for a Swift package change" "snapshot-test bazel-ios bazel-build-files" 'ios/Packages/Home/Sources/Home/HomeView.swift'
expect "builds iOS for a package manifest" "snapshot-test bazel-ios bazel-build-files" 'ios/Packages/TraktAuthKit/Package.swift'
expect "builds iOS for the Swift package pins" "bazel-ios bazel-build-files bazel-config" 'bazel/spm/Package.resolved'
expect "checks the app for a Swift macro change" "snapshot-test bazel-ios bazel-build-files" 'bazel/rules/swift/defs.bzl'
expect "builds iOS for the Swift BUILD file generator" "snapshot-test bazel-ios bazel-build-files bazel-config" 'bazel/tools/generate_swift_build_files.py'
expect "builds iOS for the pins artifact check" "bazel-ios bazel-scripts" 'scripts/ci/check-bazel-pins-artifact.sh'
expect "builds iOS for the Swift package BUILD file" "snapshot-test bazel-ios bazel-build-files" 'ios/Packages/Home/BUILD.bazel'
expect "checks the app for the iOS framework imports" "snapshot-test bazel-ios bazel-build-files" 'ios/BUILD.bazel'
expect "checks the app for a change to the push filter" "bazel-ios $all_tests" 'scripts/ci/ci-push-changes.sh'
expect "marks a Bazel version change" "bazel-ios bazel-build-files bazel-config bazel-module bazel-android" '.bazelversion'
expect "marks a Bazel module change next to its lock" "snapshot-test bazel-ios bazel-build-files bazel-config bazel-module bazel-android" 'MODULE.bazel\nMODULE.bazel.lock'
expect "skips the Bazel module mark for the lock alone" "bazel-ios bazel-build-files bazel-config bazel-android" 'MODULE.bazel.lock'
expect "skips the Bazel module mark for a generated module include" "bazel-ios bazel-build-files bazel-config bazel-android" 'bazel/generated.MODULE.bazel'
expect "runs nothing for an empty diff" "" ''
expect "runs all suites for change filter tests" "bazel-ios $all_tests" 'scripts/ci/test-ci-changes.sh'
expect "runs all suites for push filter tests" "bazel-ios $all_tests" 'scripts/ci/test-ci-push-changes.sh'
expect "checks compiler plugin targets against the generator" "snapshot-test bazel-ios bazel-build-files bazel-android" 'bazel/rules/plugins/BUILD.bazel'
expect "checks generated files for a Gradle setup change" "bazel-ios bazel-build-files bazel-android" '.github/actions/setup-gradle/action.yml'
expect "tests the Xcode script on macOS" "bazel-ios bazel-xcode" 'scripts/ci/test-write-bazel-xcode-config.sh'
expect "runs the cache tests when a test changes" "bazel-ios bazel-scripts" 'scripts/ci/test-delete-old-caches.sh'
expect "runs metrics tests when a test changes" "bazel-metrics" 'scripts/metrics/test_scheduled_runs.py'
expect "tests the benchmark script" "bazel-ios bazel-benchmark" 'scripts/ci/bazel-ios-benchmark.sh'
expect "runs benchmark tests when a test changes" "bazel-ios bazel-benchmark" 'scripts/ci/test-bazel-ios-swift-benchmark.sh'
expect "checks the benchmark edits to Swift" "snapshot-test bazel-ios bazel-benchmark bazel-build-files" 'ios/Packages/Settings/Sources/Settings/SettingsView.swift'
expect "checks the benchmark edits to Kotlin" "bazel-ios bazel-benchmark" 'data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager.kt'
expect "runs all affected suites for a mixed change" "snapshot-test bazel-ios bazel-scripts bazel-build-files bazel-config" 'scripts/ci/check-bazel-pins-artifact.sh\nbazel/tools/generate_build_files.py\nbazel/rules/swift/defs.bzl'
expect "checks the app and snapshots for the generator settings" "snapshot-test bazel-ios bazel-build-files bazel-config bazel-android" 'bazel/app.json'

expect "checks the benchmark without running Apple builds" "bazel-android" 'benchmark/src/main/kotlin/Startup.kt'
expect "checks the profile manifest" "bazel-android" 'app/src/main/AndroidManifest.xml'
expect "checks both platforms for test tag changes" "bazel-ios bazel-android" 'core/test-tags/src/commonMain/TestTags.kt'
expect "checks the Android Maven locks" "bazel-ios bazel-android" 'bazel/android/app/maven_lock.json'
expect "checks the Android module include" "bazel-ios bazel-android" 'bazel/android.MODULE.bazel'
expect "checks the benchmark lock" "bazel-ios bazel-android" 'bazel/android_maven_lock.json'
expect "checks the Android integration script" "bazel-android" 'scripts/ci/check-android-profile.sh'
expect "skips Android documentation" "" 'bazel/android/README.md\nbenchmark/README.md'

expect "skips generation for an existing Kotlin source edit" "bazel-ios" 'data/shows/api/src/commonMain/kotlin/Show.kt'
expect "checks a new Kotlin source directory" "bazel-ios bazel-build-files" 'data/shows/api/src/iosMain/kotlin/Show.kt' A
expect "checks a removed source directory" "bazel-ios bazel-build-files" 'data/shows/api/src/commonMain/kotlin/Show.kt' D
expect "keeps benchmark additions independent of Kotlin and Swift generation" "bazel-android" 'benchmark/src/main/kotlin/Startup.kt' A
expect "checks changes to the snapshot scheme" "snapshot-test bazel-ios bazel-build-files" 'ios/tv-maniac.xcodeproj/xcshareddata/xcschemes/Snapshots.xcscheme'
expect "checks changes to the Gradle export script" "bazel-ios bazel-build-files" 'scripts/ci/export-bazel-gradle-model.sh'
expect "checks changes to the generator check" "bazel-ios bazel-build-files" 'scripts/ci/check-bazel-build-files.sh'
expect "checks Swift imports even when the package path contains spaces" "snapshot-test bazel-ios bazel-build-files" 'ios/Packages/Home/Sources/Home/View Model.swift'
expect "checks both models for combined Android and Swift changes" "snapshot-test bazel-ios bazel-build-files bazel-android" 'benchmark/BUILD.bazel\nios/Packages/Home/Package.swift'
exit $fail
