#!/usr/bin/env bash
set -euo pipefail

report="${1:-framework-size.txt}"
./scripts/ios-framework-size.sh | tee "$report"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## iOS framework size (release, iosArm64)"
    echo '```'
    cat "$report"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi
