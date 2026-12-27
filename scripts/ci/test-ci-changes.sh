#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/ci-changes.sh"
fail=0

expect() {
  local name=$1 want=$2 files=$3 got
  got="$(printf '%b' "$files" | bash "$script" | tr '\n' ' ' | sed 's/ $//')"
  if [ "$got" = "$want" ]; then
    echo "PASS $name"
  else
    echo "FAIL $name: want '$want', got '$got'"
    fail=1
  fi
}

expect "runs nothing for docs only" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" 'docs/setup.md\nREADME.md'
expect "runs nothing for the Android app only" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" 'app/src/main/Foo.kt\nfeatures/home/ui/src/Foo.kt'
expect "runs the snapshot tests for a Swift change" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'ios/ios/App.swift'
expect "skips the snapshot tests for a Markdown file under ios" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" 'ios/README.md'
expect "runs the snapshot tests for the Fastfile" "snapshot-test=true bazel=false bazel-rules=false bazel-module=false" 'fastlane/Fastfile'
expect "runs the snapshot tests for the Gemfile lock" "snapshot-test=true bazel=false bazel-rules=false bazel-module=false" 'Gemfile.lock'
expect "runs the snapshot tests for the Bazel simulator boot script" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'scripts/ci/boot-test-simulator.sh'
expect "runs the Bazel snapshot tests for their runner script" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'scripts/ci/run-bazel-snapshot-tests.sh'
expect "runs the Bazel snapshot tests for the script that waits for their bundle" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'scripts/ci/wait-for-artifact.sh'
expect "runs everything for a change to ci.yml" "snapshot-test=true bazel=true bazel-rules=true bazel-module=false" '.github/workflows/ci.yml'
expect "runs the Bazel jobs for shared Kotlin sources" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'data/shows/implementation/src/commonMain/Foo.kt'
expect "runs the Bazel jobs for a nested BUILD file" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'core/util/BUILD.bazel'
expect "runs the Bazel jobs for a Bazel script" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'scripts/ci/check-bazel-disk-cache-size.sh'
expect "runs the Bazel jobs for the framework header script" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'scripts/ci/copy-framework-headers.sh'
expect "runs the Bazel jobs for the build data script" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'scripts/metrics/bazel-build-data.py'
expect "runs the Bazel jobs for the script that adds an entry" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'scripts/metrics/append.py'
expect "skips the Bazel jobs for another metrics script" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" 'scripts/metrics/r8-scores.py'
expect "runs the Bazel jobs for the version catalog" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'gradle/libs.versions.toml'
expect "skips the Bazel jobs for an unrelated script" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" 'scripts/ci/enable-kvm.sh'
expect "skips the Bazel jobs for the Android app sources" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" 'app/src/main/Foo.kt\nsite/assets/models.js'
expect "runs the Bazel rule tests for a macro change" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'bazel/rules/kmp/defs.bzl'
expect "runs the Bazel rule tests for the Bazel module file" "snapshot-test=false bazel=true bazel-rules=true bazel-module=true" 'MODULE.bazel'
expect "runs the Bazel rule tests for the Kotlin upgrade script" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'scripts/update-bazel-kotlin.sh'
expect "runs the Bazel tool tests for the Gradle wrapper" "snapshot-test=false bazel=false bazel-rules=true bazel-module=false" 'gradle/wrapper/gradle-wrapper.properties'
expect "runs the Bazel tool tests for the BUILD file generator" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'bazel/tools/generate_build_files.py'
expect "runs the Bazel rule tests for a change to the change filter" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'scripts/ci/ci-changes.sh'
expect "runs the Bazel rule tests for the KSP classpath check" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'scripts/ci/check-bazel-ksp-headers.sh'
expect "runs the Bazel rule tests for the Xcode description" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'scripts/ci/write-bazel-xcode-config.sh'
expect "runs the Bazel jobs for a Swift package change" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'ios/Packages/Home/Sources/Home/HomeView.swift'
expect "runs the Bazel jobs for a package manifest" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'ios/Packages/TraktAuthKit/Package.swift'
expect "runs the Bazel jobs for the Swift package pins" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'bazel/spm/Package.resolved'
expect "runs the Bazel rule tests for a Swift macro change" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'bazel/rules/swift/defs.bzl'
expect "runs the Bazel jobs for the Swift BUILD file generator" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'bazel/tools/generate_swift_build_files.py'
expect "runs the Bazel jobs for the pins artifact check" "snapshot-test=false bazel=true bazel-rules=false bazel-module=false" 'scripts/ci/check-bazel-pins-artifact.sh'
expect "runs the Bazel jobs for the Swift package BUILD file" "snapshot-test=true bazel=true bazel-rules=false bazel-module=false" 'ios/Packages/Home/BUILD.bazel'
expect "runs the Bazel rule tests for the iOS framework imports" "snapshot-test=true bazel=true bazel-rules=true bazel-module=false" 'ios/BUILD.bazel'
expect "runs the Bazel rule tests for a change to the push filter" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'scripts/ci/ci-push-changes.sh'
expect "marks a Bazel version change" "snapshot-test=false bazel=true bazel-rules=true bazel-module=true" '.bazelversion'
expect "marks a Bazel module change next to its lock" "snapshot-test=false bazel=true bazel-rules=true bazel-module=true" 'MODULE.bazel\nMODULE.bazel.lock'
expect "skips the Bazel module mark for the lock alone" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'MODULE.bazel.lock'
expect "skips the Bazel module mark for a generated module include" "snapshot-test=false bazel=true bazel-rules=true bazel-module=false" 'bazel/generated.MODULE.bazel'
expect "runs nothing for an empty diff" "snapshot-test=false bazel=false bazel-rules=false bazel-module=false" ''

exit $fail
