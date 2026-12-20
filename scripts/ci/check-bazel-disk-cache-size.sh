#!/usr/bin/env bash
set -euo pipefail

folder=${1:?usage: check-bazel-disk-cache-size.sh <folder> <limit-kb>}
limit_kb=${2:?usage: check-bazel-disk-cache-size.sh <folder> <limit-kb>}

size_kb=$(du -sk "$folder" | cut -f1)
echo "Bazel disk cache: $size_kb KB"
save=true
if [ "$size_kb" -gt "$limit_kb" ]; then
  echo "::warning::over the $limit_kb KB limit: not saving" >&2
  save=false
fi
echo "save=$save" >> "${GITHUB_OUTPUT:-/dev/null}"
