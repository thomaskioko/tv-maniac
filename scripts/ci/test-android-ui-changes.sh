#!/usr/bin/env bash
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/android-ui-changes.sh"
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
  local name=$1 expected=$2 base=${3:-HEAD^} result
  result=$(bash "$script" "$base")
  if [[ "$result" != "changed=$expected" ]]; then
    echo "FAIL $name: expected changed=$expected, got $result"
    exit 1
  fi
  echo "PASS $name"
}

commit .github/workflows/ci.yml scripts/ci/ci-changes.sh gradle/libs.versions.toml \
  features/home/ui/build.gradle.kts features/home/ui/src/main/BUILD.bazel android-designsystem/README.md
expect "skip CI, build files and documentation" false

commit data/shows/api/src/commonMain/Show.kt features/home/presenter/src/commonMain/HomePresenter.kt \
  ios/HomeView.swift app/src/main/kotlin/App.kt app/src/main/res/xml/backup_rules.xml \
  app/src/main/generated/baselineProfiles/baseline-prof.txt
expect "skip non-UI Kotlin, iOS and baseline profiles" false
expect "skip an empty diff" false HEAD

screen=features/home/ui/src/main/kotlin/HomeScreen.kt
commit "$screen"
expect "run for a Compose screen" true
commit README.md
expect "skip a push that only changes documentation" false
expect "include the first commit of a multi-commit push" true HEAD~2

base=$(git rev-parse HEAD~2)
git clone -q --depth=2 "file://$tmp/repo" "$tmp/shallow"
(
  cd "$tmp/shallow"
  git sparse-checkout set scripts/ci
  expect "fetch the base of a push outside a shallow checkout" true "$base"
)

git mv "$screen" Home.kt
git commit -qm "Move the screen out of the UI module"
expect "include the old path of a renamed screen" true

for file in \
  features/home/ui/src/main/java/Home.kt \
  features/home/ui/src/test/kotlin/HomeScreenTest.kt \
  features/home/ui/src/test/screenshots/home.png \
  android-designsystem/src/main/kotlin/Poster.kt \
  android-designsystem/src/main/res/font/title.ttf \
  navigation/ui/src/main/kotlin/ScreenContent.kt \
  core/theme/api/src/commonMain/kotlin/Theme.kt \
  core/screenshot-tests/src/main/kotlin/RoborazziScreenshotUtil.kt \
  i18n/generator/src/commonMain/moko-resources/base/strings.xml \
  app/src/main/res/values/themes.xml \
  app/src/main/kotlin/com/thomaskioko/tvmaniac/app/MainActivity.kt; do
  commit "$file"
  expect "run for $file" true
done
