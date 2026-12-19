#!/usr/bin/env bash
# Prints the size of the Bazel caches the job saves, and each external repository over 100 MB.
set -uo pipefail

du -sh ~/.cache/bazel-disk ~/.cache/bazel-repo 2>/dev/null
for link in "$(bazel info output_base)"/external/*; do
  [ -L "$link" ] || continue
  du -sk "$(readlink "$link")" | awk -v name="$(basename "$link")" '$1 > 100000 { printf "%d MB %s\n", $1 / 1024, name }'
done | sort -n
exit 0
