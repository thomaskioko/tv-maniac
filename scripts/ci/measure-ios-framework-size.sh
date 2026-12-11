#!/usr/bin/env bash
set -euo pipefail

# Usage: measure-ios-framework-size.sh [report] [path-to-framework-binary] [summary title]
report="${1:-framework-size.txt}"
title="${3:-release, iosArm64}"
./scripts/ios-framework-size.sh ${2:+"$2"} | tee "$report"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## iOS framework size ($title)"
    echo '```'
    cat "$report"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi
