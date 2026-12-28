#!/usr/bin/env bash
# Print the open Renovate PR number, or nothing if the branch has changed.
set -euo pipefail

branch=${1:?expected the branch}
sha=${2:?expected the commit}
[[ "$branch" == renovate/?* ]] || exit 0

gh api --method GET "repos/$GITHUB_REPOSITORY/pulls" -f state=open -f head="${GITHUB_REPOSITORY_OWNER}:$branch" |
  jq -r --arg repo "$GITHUB_REPOSITORY" --arg sha "$sha" --arg branch "$branch" '
    first(.[] | select(.user.login == "renovate[bot]" and .head.repo.full_name == $repo
                       and .head.sha == $sha and .head.ref == $branch) | .number) // empty'
