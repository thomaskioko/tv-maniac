#!/bin/bash
set -euo pipefail

snapshots="ios/Packages/*/Tests/*/__Snapshots__/*"
# The Bazel POC sets both, because its branch takes the place of main.
base_branch="${SNAPSHOT_BASE_BRANCH:-main}"
update_branch="${SNAPSHOT_UPDATE_BRANCH:-ios-snapshot-updates}"
title="Update iOS snapshots"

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
  echo "This PR updates the iOS snapshots that failed on \`${base_branch}\` in [run ${GITHUB_RUN_ID}](${run_url}). Check each image before you merge."
  echo
  echo "## Changes"
  git diff --cached --name-only -- "$snapshots" | sed "s/^/- Update \`/; s/\$/\`/"
} > "$body_file"

git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git checkout -B "$update_branch"
git commit -m "$title"
git push --force origin "$update_branch"

if [ "$(gh pr view "$update_branch" --json state --jq .state 2>/dev/null)" = "OPEN" ]; then
  gh pr edit "$update_branch" --body-file "$body_file"
else
  gh pr create --base "$base_branch" --head "$update_branch" --title "$title" --body-file "$body_file"
fi
