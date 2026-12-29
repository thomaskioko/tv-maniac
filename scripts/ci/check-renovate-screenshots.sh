#!/usr/bin/env bash
set -euo pipefail

pull_request="${1:?usage: check-renovate-screenshots.sh <pull request number>}"
label="screenshots-approved"

# A new push starts at attempt 1, so an approval of older screenshots does not cover new ones.
if [ "${GITHUB_RUN_ATTEMPT:-1}" -gt 1 ]; then
  labels=$(gh pr view "$pull_request" --repo "$GITHUB_REPOSITORY" --json labels --jq '.labels[].name')
  if grep -qxF "$label" <<< "$labels"; then
    echo "The screenshot changes are approved."
    exit 0
  fi
fi

echo "::error::This update changes screenshots. Check the diff report on the pull request. To accept it, add the $label label and re-run this job."
exit 1
