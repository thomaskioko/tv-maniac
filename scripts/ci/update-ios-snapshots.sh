#!/bin/bash
set -euo pipefail

snapshots="ios/Packages/*/Tests/*/__Snapshots__/*"
update_branch="ios-snapshot-updates"
title="test: Update the iOS snapshot baselines"
commit_message="Update the iOS snapshot baselines"
label="snapshots-updates"

git add -- "$snapshots"

if git diff --cached --quiet -- "$snapshots"; then
  echo "no changes"
  exit 0
fi

echo "there are changes"

run_url="${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}/actions/runs/${GITHUB_RUN_ID}"
body_file=$(mktemp)
{
  echo "## Description"
  echo "This PR updates the iOS snapshots that failed on \`main\` in [run ${GITHUB_RUN_ID}](${run_url})."
} > "$body_file"

git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git checkout -B "$update_branch"
git commit -m "$commit_message"
git push --force origin "$update_branch"

if [ "$(gh pr view "$update_branch" --json state --jq .state 2>/dev/null)" = "OPEN" ]; then
  gh pr edit "$update_branch" --title "$title" --body-file "$body_file" --add-label "$label"
else
  gh pr create --base main --head "$update_branch" --title "$title" --body-file "$body_file" --label "$label"
fi
