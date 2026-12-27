#!/usr/bin/env bash
set -euo pipefail

files="$(cat)"
builds="$(grep -vE '\.md$|^docs/|^app/|^features/[^/]+/ui/|^android-designsystem/|^benchmark/' <<< "$files" || true)"

matches() {
  if grep -qE "$1" <<< "$2"; then echo true; else echo false; fi
}

echo "snapshot-test=$(matches '^(ios/|scripts/ci/boot-test-simulator\.sh$|scripts/ci/(run-bazel-snapshot-tests|wait-for-artifact)\.sh$|fastlane/Fastfile$|Gemfile(\.lock)?$|\.github/actions/setup-ios/|\.github/workflows/ci\.yml$)' "$(grep -vE '\.md$' <<< "$files" || true)")"
echo "bazel=$(matches '^(ios/.*|\.bazelrc|\.bazelversion|MODULE\.bazel(\.lock)?|REPO\.bazel|bazel/.*|(.*/)?BUILD\.bazel|scripts/ci/[^/]*(bazel[^/]*|delete-old-caches\.sh|framework-headers\.sh|ci-(push-)?changes\.sh|boot-test-simulator\.sh|wait-for-artifact\.sh)|scripts/metrics/((test_)?append|[^/]*bazel[^/]*)\.py|scripts/(test-)?update-bazel-kotlin\.sh|gradle/libs\.versions\.toml|gradle\.properties|settings\.gradle\.kts|(.*/)?build\.gradle\.kts|(.*/)?src/.*|\.github/workflows/ci\.yml)$' "$builds")"
echo "bazel-rules=$(matches '^(ios/BUILD\.bazel|\.bazelrc|\.bazelversion|MODULE\.bazel(\.lock)?|REPO\.bazel|bazel/.*|scripts/ci/(ci-changes|ci-push-changes|check-bazel-ksp-headers|(test-)?write-bazel-xcode-config)\.sh|scripts/(test-)?update-bazel-kotlin\.sh|gradle/libs\.versions\.toml|gradle/gradle-daemon-jvm\.properties|gradle/wrapper/.*|\.github/actions/setup-gradle/.*|\.github/workflows/ci\.yml)$' "$builds")"
echo "bazel-module=$(matches '^(MODULE\.bazel|\.bazelversion)$' "$builds")"
