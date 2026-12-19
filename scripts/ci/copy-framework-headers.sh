#!/usr/bin/env bash
# Copies no binary: a Gradle link with the app keys puts them in the binary.
set -euo pipefail

out=${1:?Usage: copy-framework-headers.sh <folder> <framework>...}
shift
[ "$#" -gt 0 ] || { echo "Usage: copy-framework-headers.sh <folder> <framework>..." >&2; exit 1; }

for framework in "$@"; do
  name=$(basename "$framework")
  mkdir -p "$out/$name"
  cp -R "$framework/Headers" "$framework/Modules" "$framework/Info.plist" "$out/$name/"
done
git rev-parse HEAD > "$out/commit"
