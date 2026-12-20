#!/usr/bin/env bash
set -euo pipefail

report=app/build/outputs/mapping/release/configanalyzer.html
apk=app/build/outputs/apk/release/app-release.apk
last="${RUNNER_TEMP:-/tmp}/last-r8.json"
label="r8-score"
title="R8 optimization score dropped"

git fetch --depth=1 origin +metrics:refs/remotes/origin/metrics || true
git show origin/metrics:performance/r8.json > "$last" 2>/dev/null || echo "[]" > "$last"

python3 scripts/metrics/r8-scores.py "$report" --apk "$apk" |
  python3 scripts/metrics/append.py performance/r8.json --event "${EVENT:?}" --commit "${GITHUB_SHA:?}"

body=$(python3 scripts/metrics/r8-scores.py "$report" --drop-from "$last")
[ -z "$body" ] && exit 0

body="$body

Commit: $GITHUB_SERVER_URL/$GITHUB_REPOSITORY/commit/$GITHUB_SHA"
open_issue=$(gh issue list --repo "$GITHUB_REPOSITORY" --label "$label" --state open --json number --jq '.[0].number // empty')
if [ -n "$open_issue" ]; then
  gh issue comment "$open_issue" --repo "$GITHUB_REPOSITORY" --body "$body"
else
  gh label create "$label" --repo "$GITHUB_REPOSITORY" --color B60205 \
    --description "A change lowered the R8 optimization score" --force
  gh issue create --repo "$GITHUB_REPOSITORY" --title "$title" --label "$label" --body "$body"
fi
