#!/usr/bin/env bash
# Only a current Renovate PR in this repository may request a pin update.
set -euo pipefail

branch=${1:?expected the branch}
sha=${2:?expected the commit}
run=${3:?expected the CI run ID}
attempt=${4:?expected the CI run attempt}

pr=$(bash "$(dirname "$0")/current-renovate-pr.sh" "$branch" "$sha")
if [[ -z "$pr" ]]; then
  echo "No open Renovate PR still points to this commit."
  exit 0
fi

api="repos/$GITHUB_REPOSITORY"
jobs=$(gh api "$api/actions/runs/$run/attempts/$attempt/jobs?per_page=100")
failed() {
  jq -e --arg job "$1" 'any(.jobs[]; .name == $job and .conclusion == "failure")' <<< "$jobs" >/dev/null
}

if failed bazel-android-check; then
  echo "android=true" >> "$GITHUB_OUTPUT"
fi
if failed bazel-build-files-check; then
  echo "shared=true" >> "$GITHUB_OUTPUT"
  exit 0
fi

files=$(gh api --paginate "$api/pulls/$pr/files?per_page=100" --jq '.[] | .filename, (.previous_filename // empty)')
if grep -Fx -e MODULE.bazel -e .bazelversion <<< "$files" >/dev/null; then
  echo "shared=true" >> "$GITHUB_OUTPUT"
fi
