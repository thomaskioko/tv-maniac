#!/usr/bin/env bash
set -euo pipefail

base=${1:-HEAD^1}
# A multi-commit push can start before the shallow checkout.
if ! git cat-file -e "$base^{commit}" 2>/dev/null; then
  git fetch --no-tags --depth=1 origin "$base"
fi

# Include both sides of moves so a screen removed from a UI module still counts.
files=$(git diff --name-only --no-renames "$base" HEAD -- \
  ':(glob)features/*/ui/src/**' \
  android-designsystem/src navigation/ui/src core/theme/api/src core/screenshot-tests/src \
  i18n/generator/src/commonMain/moko-resources i18n/generator/src/androidMain/kotlin \
  ':(glob)app/src/main/**/MainActivity.kt' ':(glob)app/src/*/res/**' \
  ':(glob,exclude)app/src/*/res/xml/**' ':(glob,exclude)**/BUILD.bazel' ':(glob,exclude)**/*.md')

if [[ -n "$files" ]]; then
  echo "changed=true"
else
  echo "changed=false"
fi
