#!/usr/bin/env bash
set -euo pipefail

: "${EVENT:?EVENT is not set}"
commit="${GITHUB_SHA:-$(git rev-parse HEAD)}"
./scripts/ios-framework-size.sh --csv | python3 scripts/metrics/append.py size/ios-framework.json --event "$EVENT" --commit "$commit"
python3 scripts/ios-framework-size-analysis.py --csv | python3 scripts/metrics/append.py size/ios-modules.json --event "$EVENT" --commit "$commit"
