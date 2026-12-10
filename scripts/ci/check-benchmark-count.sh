#!/usr/bin/env bash
set -euo pipefail

results="$1"
series="${2:-}"
new_count=$(grep -c , "$results" || true)
old_count=0
if [ -n "$series" ] && [ -s "$series" ]; then
  old_count=$(python3 -c 'import json, sys; entries = json.load(open(sys.argv[1])); print(len(entries[-1]["values"]) if entries else 0)' "$series")
fi
summary="This run measured $new_count benchmark values. The last recorded run had $old_count."

echo "$summary"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "$summary" >> "$GITHUB_STEP_SUMMARY"
fi

if (( new_count == 0 )); then
  echo "::error::This run measured no benchmark values."
  exit 1
fi
if (( new_count * 100 < old_count * 90 )); then
  echo "::error::This run measured $new_count benchmark values, more than 10% fewer than the $old_count of the last recorded run."
  exit 1
fi
