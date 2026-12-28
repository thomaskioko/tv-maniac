#!/usr/bin/env bash
# Only a current Renovate PR in this repository may request a pin update.
set -euo pipefail

branch=${1:?expected the branch}
sha=${2:?expected the commit}
run=${3:?expected the CI run ID}
[[ "$branch" == renovate/?* ]] || exit 0

api="repos/$GITHUB_REPOSITORY"
pr=$(gh api --method GET "$api/pulls" -f state=open -f head="${GITHUB_REPOSITORY_OWNER}:$branch" |
  jq -r --arg repo "$GITHUB_REPOSITORY" --arg sha "$sha" --arg branch "$branch" '
    .[] | select(.head.repo.full_name == $repo and .head.sha == $sha and .head.ref == $branch) | .number' | head -n 1)
if [[ -z "$pr" ]]; then
  echo "No open Renovate PR still points to this commit."
  exit 0
fi

jobs=$(gh api "$api/actions/runs/$run/jobs?per_page=100")
if jq -e 'any(.jobs[]; (.name == "bazel-build-files-check" or .name == "bazel-android-check") and .conclusion == "failure")' <<< "$jobs" >/dev/null; then
  echo "update=true" >> "$GITHUB_OUTPUT"
  exit 0
fi

files=$(gh api --paginate "$api/pulls/$pr/files?per_page=100" --jq '.[] | .filename, (.previous_filename // empty)')
if grep -Fx -e MODULE.bazel -e .bazelversion <<< "$files" >/dev/null; then
  echo "update=true" >> "$GITHUB_OUTPUT"
fi
