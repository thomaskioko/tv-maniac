#!/usr/bin/env bash
set -euo pipefail

pull_request="${1:?usage: check-renovate-screenshots.sh <pull request number>}"
label="screenshots-approved"

# The first attempt posts the report, so nobody can have approved it yet.
# A run keeps its creation time when it is re-run, and each push creates a new run.
# So an approval from before this run is for older screenshots.
created=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID" --jq '.created_at')
latest=$(gh api --paginate "repos/$GITHUB_REPOSITORY/issues/$pull_request/events?per_page=100" \
  --jq ".[] | select((.event == \"labeled\" or .event == \"unlabeled\") and .label.name == \"$label\") | \"\(.event) \(.created_at)\"" | tail -1)

if [[ "${GITHUB_RUN_ATTEMPT:-1}" -gt 1 && "$latest" == "labeled "* && "${latest#labeled }" > "$created" ]]; then
  echo "The screenshot changes are approved."
  exit 0
fi

echo "::error::This update changes screenshots. Check the diff report on the pull request. To accept it, add the $label label and re-run this job. Remove the label first if it is already there."
exit 1
