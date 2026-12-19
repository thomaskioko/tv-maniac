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

expect "runs nothing for docs only" "build-ios=false snapshot-test=false bazel=false" 'docs/setup.md\nREADME.md'
expect "runs nothing for the Android app only" "build-ios=false snapshot-test=false bazel=false" 'app/src/main/Foo.kt\nfeatures/home/ui/src/Foo.kt'
expect "runs the iOS build and the snapshot tests for a Swift change" "build-ios=true snapshot-test=true bazel=false" 'ios/ios/App.swift'
expect "skips the snapshot tests for a Markdown file under ios" "build-ios=false snapshot-test=false bazel=false" 'ios/README.md'
expect "runs the snapshot tests for the Fastfile" "build-ios=true snapshot-test=true bazel=false" 'fastlane/Fastfile'
expect "runs the snapshot tests for the Gemfile lock" "build-ios=true snapshot-test=true bazel=false" 'Gemfile.lock'
expect "runs everything for a change to ci.yml" "build-ios=true snapshot-test=true bazel=true" '.github/workflows/ci.yml'
expect "runs the Bazel jobs for shared Kotlin sources" "build-ios=true snapshot-test=false bazel=true" 'data/shows/implementation/src/commonMain/Foo.kt'
expect "runs the Bazel jobs for a nested BUILD file" "build-ios=true snapshot-test=false bazel=true" 'core/util/BUILD.bazel'
expect "runs the Bazel jobs for a Bazel script" "build-ios=true snapshot-test=false bazel=true" 'scripts/ci/check-bazel-disk-cache-size.sh'
expect "runs the Bazel jobs for the framework header script" "build-ios=true snapshot-test=false bazel=true" 'scripts/ci/copy-framework-headers.sh'
expect "runs the Bazel jobs for the version catalog" "build-ios=true snapshot-test=false bazel=true" 'gradle/libs.versions.toml'
expect "skips the Bazel jobs for an unrelated script" "build-ios=true snapshot-test=false bazel=false" 'scripts/ci/enable-kvm.sh'
expect "skips the Bazel jobs for the Android app sources" "build-ios=true snapshot-test=false bazel=false" 'app/src/main/Foo.kt\nsite/assets/models.js'
expect "runs nothing for an empty diff" "build-ios=false snapshot-test=false bazel=false" ''

exit $fail
