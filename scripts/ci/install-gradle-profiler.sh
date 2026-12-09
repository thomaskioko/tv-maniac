#!/usr/bin/env bash
set -euo pipefail

version="${1:?Usage: install-gradle-profiler.sh <version>}"
target="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/gradle-profiler"

mkdir -p "$target"
curl -fsSL -o "$target/gradle-profiler.zip" \
  "https://github.com/gradle/gradle-profiler/releases/download/v${version}/gradle-profiler-${version}.zip"
unzip -q -o "$target/gradle-profiler.zip" -d "$target"
bin="$target/gradle-profiler-${version}/bin"
"$bin/gradle-profiler" --version
if [ -n "${GITHUB_PATH:-}" ]; then
  echo "$bin" >> "$GITHUB_PATH"
fi
