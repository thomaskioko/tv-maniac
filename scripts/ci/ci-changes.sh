#!/usr/bin/env bash
set -euo pipefail

# --name-status --no-renames reports both sides of a move as a deletion and an addition.
changes=$(cat)
files=$(cut -f2- <<< "$changes")
ignore='\.md$|^docs/|^app/|^features/[^/]+/ui/|^android-designsystem/|^benchmark/'
builds="$(grep -vE "$ignore" <<< "$files" || true)"
gradle='gradle/(libs\.versions\.toml|wrapper/.*|gradle-daemon-jvm\.properties)|gradlew|gradle\.properties|settings\.gradle\.kts|(.*/)?build\.gradle\.kts|\.github/actions/setup-gradle/.*'

matches() {
  if grep -qE "$1" <<< "$2"; then echo true; else echo false; fi
}

echo "snapshot-test=$(matches '^(ios/|MODULE\.bazel$|bazel/(app\.json|rules/|tools/)|scripts/ci/boot-test-simulator\.sh$|scripts/ci/(run-bazel-snapshot-tests|wait-for-artifact)\.sh$|fastlane/Fastfile$|Gemfile(\.lock)?$|\.github/actions/setup-ios/|\.github/workflows/ci\.yml$)' "$(grep -vE '\.md$' <<< "$files" || true)")"
ios='ios/.*|\.bazelignore|\.bazelrc|\.bazelversion|MODULE\.bazel(\.lock)?|REPO\.bazel|bazel/.*|(.*/)?BUILD\.bazel|scripts/ci/[^/]*(bazel[^/]*|delete-old-caches\.sh|framework-headers\.sh|ci-(push-)?changes\.sh|boot-test-simulator\.sh|wait-for-artifact\.sh)|scripts/metrics/((test_)?append|[^/]*bazel[^/]*)\.py|scripts/(test-)?update-bazel-kotlin\.sh|(.*/)?src/.*|\.github/workflows/ci\.yml'
echo "bazel-ios=$(matches "^($ios|$gradle)$" "$builds")"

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

# Check module resolution and the Kotlin upgrade script when their inputs change.
generator='bazel/tools/.*|bazel/app\.json|scripts/(test-)?update-bazel-kotlin\.sh'
xcode='scripts/ci/(test-)?write-bazel-xcode-config\.sh'

# Swift package imports determine framework dependencies. Gradle exports the
# Kotlin source directories, so adding or deleting a file can change the model.
generated="$bazel_config|$generator|$gradle"'|(.*/)?BUILD\.bazel|bazel/rules/.*|scripts/ci/(check-bazel-build-files|export-bazel-gradle-model)\.sh'
generated+='|ios/Packages/.*\.swift|ios/.*\.xcscheme'
source_changes=$(awk -F '\t' '$1 == "A" || $1 == "D" {print $2}' <<< "$changes")
source_changes=$(grep -vE "$ignore" <<< "$source_changes" || true)
if grep -qE '/src/[^/]+Main/kotlin/' <<< "$source_changes"; then
  echo "bazel-build-files=true"
else
  echo "bazel-build-files=$(matches "^($generated)$" "$builds")"
fi

echo "bazel-config=$(matches "^($bazel_config|$generator)$" "$builds")"
echo "bazel-xcode=$(matches "^($ci|$xcode)$" "$builds")"
echo "bazel-module=$(matches '^(MODULE\.bazel|\.bazelversion)$' "$builds")"

# Check the app's Android integration without starting Apple builds for benchmark changes.
android="$ci"'|\.bazel(rc|version|ignore)|MODULE\.bazel(\.lock)?|REPO\.bazel|BUILD\.bazel|compose-stability\.conf|version\.txt'
android+='|bazel/(BUILD\.bazel|android/.*|android\.MODULE\.bazel|android_maven_lock\.json|app\.json|tools/app_rules\.py|generated\.MODULE\.bazel|maven_lock\.json|rules/plugins/.*)'
android+='|benchmark/.*|core/test-tags/.*|app/src/main/AndroidManifest\.xml|.*/src/(androidMain|main)/BUILD\.bazel'
android+="|$gradle"'|scripts/ci/check-android-profile\.sh'
echo "bazel-android=$(matches "^($android)$" "$(grep -vE '\.md$|^docs/' <<< "$files" || true)")"
