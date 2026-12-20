#!/usr/bin/env bash
set -euo pipefail

report="${1:-framework-size.txt}"
./scripts/ios-framework-size.sh ${2:+"$2"} | tee "$report"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## iOS framework size (release, iosArm64${2:+, $2})"
    echo '```'
    cat "$report"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi
