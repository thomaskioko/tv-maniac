#!/usr/bin/env bash
set -euo pipefail

files="$(cat)"
builds="$(grep -vE '\.md$|^docs/|^app/|^features/[^/]+/ui/|^android-designsystem/|^benchmark/' <<< "$files" || true)"

matches() {
  if grep -qE "$1" <<< "$2"; then echo true; else echo false; fi
}

echo "snapshot-test=$(matches '^(ios/|MODULE\.bazel$|bazel/(app\.json|rules/|tools/)|scripts/ci/boot-test-simulator\.sh$|scripts/ci/(run-bazel-snapshot-tests|wait-for-artifact)\.sh$|fastlane/Fastfile$|Gemfile(\.lock)?$|\.github/actions/setup-ios/|\.github/workflows/ci\.yml$)' "$(grep -vE '\.md$' <<< "$files" || true)")"
echo "bazel=$(matches '^(ios/.*|\.bazelignore|\.bazelrc|\.bazelversion|MODULE\.bazel(\.lock)?|REPO\.bazel|bazel/.*|(.*/)?BUILD\.bazel|scripts/ci/[^/]*(bazel[^/]*|delete-old-caches\.sh|framework-headers\.sh|ci-(push-)?changes\.sh|boot-test-simulator\.sh|wait-for-artifact\.sh)|scripts/metrics/((test_)?append|[^/]*bazel[^/]*)\.py|scripts/(test-)?update-bazel-kotlin\.sh|gradle/wrapper/.*|gradlew|gradle/gradle-daemon-jvm\.properties|\.github/actions/setup-gradle/.*|gradle/libs\.versions\.toml|gradle\.properties|settings\.gradle\.kts|(.*/)?build\.gradle\.kts|(.*/)?src/.*|\.github/workflows/ci\.yml)$' "$builds")"

# Keep the suites independent of the app build and of each other.
ci='\.github/workflows/ci\.yml|scripts/ci/(test-)?ci-(push-)?changes\.sh'
bazel_config="$ci"'|\.bazel(rc|version|ignore)|MODULE\.bazel(\.lock)?|REPO\.bazel|bazel/(BUILD\.bazel|generated\.MODULE\.bazel|maven_lock\.json|spm/.*)'
scripts='scripts/ci/(test-)?(delete-old-caches|check-bazel-(disk-cache-size|pins-artifact|branch-head)|copy-framework-headers|compare-bazel-gradle-frameworks|run-bazel-snapshot-tests|wait-for-artifact)\.sh'
# test-bazel-ios-swift-benchmark.sh mutates these four tracked files in a temporary repository.
benchmark='scripts/ci/(test-)?bazel-ios-(build|benchmark|swift-benchmark)\.sh'
benchmark+='|ios/Packages/(Settings/Sources/Settings/SettingsView|Components/Sources/Components/BadgeChip|CoreKit/Sources/CoreKit/CoreLogger)\.swift'
benchmark+='|data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager\.kt'

echo "bazel-scripts=$(matches "^($ci|$scripts)$" "$files")"
echo "bazel-benchmark=$(matches "^($ci|$benchmark)$" "$files")"
echo "bazel-metrics=$(matches "^($ci|scripts/metrics/.*)$" "$files")"

# Keep the app's module resolution and Kotlin upgrade checks until the CI handoff.
generator='bazel/tools/.*|bazel/app\.json|scripts/(test-)?update-bazel-kotlin\.sh'
rules='scripts/ci/(test-)?write-bazel-xcode-config\.sh'

echo "bazel-tools=$(matches "^($bazel_config|$generator)$" "$builds")"
echo "bazel-rules=$(matches "^($ci|$rules)$" "$builds")"
echo "bazel-module=$(matches '^(MODULE\.bazel|\.bazelversion)$' "$builds")"
