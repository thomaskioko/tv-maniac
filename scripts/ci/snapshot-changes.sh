#!/usr/bin/env bash
set -euo pipefail

# Both platforms need fresh reference images and test results on main.
if [[ "${GITHUB_EVENT_NAME:-pull_request}" != pull_request ]]; then
  echo "android=true"
  echo "ios=true"
  exit 0
fi

# The first parent of the PR merge commit is the base branch. Count both sides of moves.
changed() {
  local platform=$1 files
  shift
  files=$(git diff --name-only --no-renames HEAD^1 HEAD -- "$@" ':(glob,exclude)**/*.md')
  if [[ -n "$files" ]]; then
    echo "$platform=true"
  else
    echo "$platform=false"
  fi
}

# Dependency updates can change how a screen looks without a change to its source.
changed android \
  gradle/libs.versions.toml \
  ':(glob)features/*/ui/src/**' \
  android-catalog/src android-designsystem/src design-tokens/src navigation/ui/src core/theme/api/src core/screenshot-tests/src \
  i18n/generator/src/commonMain/moko-resources i18n/generator/src/androidMain/kotlin \
  ':(glob)app/src/main/**/MainActivity.kt' ':(glob)app/src/*/res/**' \
  ':(glob,exclude)app/src/*/res/xml/**' ':(glob,exclude)**/BUILD.bazel'

changed ios \
  ios bazel/spm \
  scripts/ci/boot-test-simulator.sh \
  scripts/ci/run-bazel-snapshot-tests.sh \
  scripts/ci/wait-for-artifact.sh
