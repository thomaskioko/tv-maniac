#!/usr/bin/env bash
set -euo pipefail

export GITHUB_EVENT_NAME=pull_request
script="$(cd "$(dirname "$0")" && pwd)/snapshot-changes.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
git init -q "$tmp/repo"
cd "$tmp/repo"
git config commit.gpgsign false
git config user.name Fixture
git config user.email fixture@example.com
git commit -qm "Base" --allow-empty

commit() {
  local file
  for file in "$@"; do
    mkdir -p "$(dirname "$file")"
    echo "change" >> "$file"
  done
  git add -A
  git commit -qm "$1"
}

expect() {
  local name=$1 android=$2 ios=$3 result
  result=$(bash "$script")
  if [[ "$result" != "android=$android"$'\n'"ios=$ios" ]]; then
    echo "FAIL $name: expected android=$android ios=$ios, got $result"
    exit 1
  fi
  echo "PASS $name"
}

git commit -qm "Empty" --allow-empty
expect "skip an empty diff" false false
GITHUB_EVENT_NAME=push expect "run both suites on main even for an empty diff" true true

commit scripts/ci/snapshot-changes.sh gradle/wrapper/gradle-wrapper.properties \
  features/home/ui/build.gradle.kts features/home/ui/src/main/BUILD.bazel android-designsystem/README.md \
  ios/Packages/README.md fastlane/Fastfile Gemfile.lock .github/actions/setup-ios/action.yml
expect "skip docs, build metadata and nightly scripts" false false

commit data/shows/api/src/commonMain/Show.kt features/home/presenter/src/commonMain/HomePresenter.kt \
  app/src/main/kotlin/App.kt app/src/main/res/xml/backup_rules.xml \
  app/src/main/generated/baselineProfiles/baseline-prof.txt
expect "skip non-UI Kotlin and baseline profiles" false false

screen=features/home/ui/src/main/kotlin/HomeScreen.kt
commit "$screen"
expect "run for a Compose screen" true false

git mv "$screen" Home.kt
git commit -qm "Move the screen out of the UI module"
expect "include the old path of a renamed screen" true false

for file in \
  gradle/libs.versions.toml \
  features/home/ui/src/main/java/Home.kt \
  features/home/ui/src/test/kotlin/HomeScreenTest.kt \
  features/home/ui/src/test/screenshots/home.png \
  android-catalog/src/main/kotlin/CatalogPage.kt \
  android-designsystem/src/main/kotlin/Poster.kt \
  design-tokens/src/main/kotlin/Themes.kt \
  android-designsystem/src/main/res/font/title.ttf \
  navigation/ui/src/main/kotlin/ScreenContent.kt \
  core/theme/api/src/commonMain/kotlin/Theme.kt \
  core/screenshot-tests/src/main/kotlin/RoborazziScreenshotUtil.kt \
  i18n/generator/src/commonMain/moko-resources/base/strings.xml \
  i18n/generator/src/androidMain/kotlin/Strings.kt \
  app/src/main/res/values/themes.xml \
  app/src/main/kotlin/com/thomaskioko/tvmaniac/app/MainActivity.kt; do
  commit "$file"
  expect "run for $file" true false
done

for file in .github/workflows/ci.yml MODULE.bazel bazel/app.json bazel/rules/swift/defs.bzl \
  bazel/tools/generate_swift_build_files.py scripts/ci/bazel-ios-build.sh; do
  commit "$file"
  expect "skip snapshots for $file" false false
done

for file in ios/HomeView.swift ios/Packages/Home/Package.swift bazel/spm/Package.resolved ios/Packages/Home/BUILD.bazel ios/Packages/Home/Tests/reference.png \
  scripts/ci/boot-test-simulator.sh scripts/ci/run-bazel-snapshot-tests.sh scripts/ci/wait-for-artifact.sh; do
  commit "$file"
  expect "run for $file" false true
done

git mv ios/HomeView.swift HomeView.swift
git commit -qm "Move the view out of iOS"
expect "include the old path of a renamed view" false true

# A shallow PR checkout sees the whole branch through the first parent of its merge.
git checkout -qb feature
commit "$screen"
commit ios/HomeView.swift
git checkout -q -
git merge -q --no-ff feature -m "Merge PR"
git clone -q --depth=2 "file://$tmp/repo" "$tmp/shallow"
cd "$tmp/shallow"
git sparse-checkout set scripts/ci
expect "run both platforms for a mixed PR" true true
