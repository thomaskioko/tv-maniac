#!/usr/bin/env bash
set -euo pipefail

cd "${1:?expected the checkout to record}"
# Only publish images actually rendered by this checkout on Ubuntu.
find . -type f -path '*/src/test/screenshots/*.png' -delete
./gradlew recordRoborazziDebug --stacktrace --rerun-tasks

if [[ -z "$(find . -type f -path '*/src/test/screenshots/*.png' -size +0c -print -quit)" ]]; then
  echo "::error::Roborazzi produced no screenshot goldens."
  exit 1
fi
mkdir -p "$RUNNER_TEMP/screenshot-goldens"
find . -type f -path '*/src/test/screenshots/*.png' -size +0c -print0 \
  | rsync -a --from0 --files-from=- ./ "$RUNNER_TEMP/screenshot-goldens/"
