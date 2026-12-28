#!/usr/bin/env bash
set -euo pipefail
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
python3 "$script_dir/../metrics/compare-swift-benchmark.py" "$@" | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
