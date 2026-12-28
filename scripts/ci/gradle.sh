#!/usr/bin/env bash
# Preserve Gradle's console output and exit code. Only numeric counts reach the summary.
set -uo pipefail

SECONDS=0
./gradlew --console=plain "$@" 2>&1 | awk '
  { print; fflush() }
  /^[0-9]+ actionable tasks?: / {
    seen = 1
    total = $1
    cached = current = 0
    for (i = 2; i <= NF; i++) {
      if ($i == "from" && $(i+1) ~ /^cache/) cached = $(i-1) + 0
      if ($i ~ /^up-to-date/) current = $(i-1) + 0
    }
  }
  END {
    summary = ENVIRON["GITHUB_STEP_SUMMARY"]
    if (summary && seen) {
      printf "- Gradle tasks: %d total, %d from cache, %d up to date\n", total, cached, current >> summary
    }
  }'
result=${PIPESTATUS[0]}
if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  echo "- Gradle took ${SECONDS}s and exited with status $result." >> "$GITHUB_STEP_SUMMARY"
fi
exit "$result"
