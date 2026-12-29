#!/usr/bin/env bash
# A job restores the downloads of an older MODULE.bazel and saves them again with its own, so the cache would only grow.
# Bazel changes the time of a .recorded_inputs file each time it uses the unpacked copy beside it.
# The archives in content_addressable are not needed next to the unpacked copies.
set -euo pipefail

cache=${1:-}
marker=${2:-}
if [[ ! -d "$cache" || ! -f "$marker" ]]; then
  echo "Usage: trim-bazel-repository-cache.sh <repository cache> <file made before the build>" >&2
  exit 1
fi

rm -rf "$cache/content_addressable" "$cache/contents/_trash"
[[ -d "$cache/contents" ]] || exit 0

find "$cache/contents" -mindepth 2 -maxdepth 2 -name '*.recorded_inputs' ! -newer "$marker" -print0 |
  while IFS= read -r -d '' inputs; do
    rm -rf "${inputs%.recorded_inputs}" "$inputs"
  done
find "$cache/contents" -mindepth 1 -maxdepth 1 -type d -empty -delete
