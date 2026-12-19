#!/usr/bin/env bash
set -euo pipefail

folder=${1:?usage: check-bazel-disk-cache-size.sh <folder> <limit-kb>}
limit_kb=${2:?usage: check-bazel-disk-cache-size.sh <folder> <limit-kb>}

size_kb=$(du -sk "$folder" | cut -f1)
echo "Bazel disk cache: $size_kb KB"
if [ "$size_kb" -gt "$limit_kb" ]; then
  echo "over the $limit_kb KB limit: not saving" >&2
  exit 1
fi
