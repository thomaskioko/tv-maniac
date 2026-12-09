#!/usr/bin/env bash
set -euo pipefail

profile="${1:-app/src/main/generated/baselineProfiles/baseline-prof.txt}"
old_rules=$(git show "HEAD:$profile" | wc -l | tr -d ' ')
new_rules=$(wc -l < "$profile" | tr -d ' ')
summary="The baseline profile has $new_rules rules. On main, it has $old_rules rules."

echo "$summary"
if [ -n "${GITHUB_OUTPUT:-}" ]; then
  {
    echo "old_rules=$old_rules"
    echo "new_rules=$new_rules"
    echo "summary=$summary"
  } >> "$GITHUB_OUTPUT"
fi
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "$summary" >> "$GITHUB_STEP_SUMMARY"
fi

if (( new_rules * 100 < old_rules * 90 )); then
  echo "::error::The new baseline profile has $new_rules rules, more than 10% fewer than the $old_rules rules on main."
  exit 1
fi
