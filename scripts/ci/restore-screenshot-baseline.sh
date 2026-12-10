#!/usr/bin/env bash
set -euo pipefail

base_sha=${1:?expected the exact base commit SHA}
for workflow in ci.yml store-screenshot.yml; do
  filters=(-f event=push -f branch=main -f head_sha="$base_sha")
  # The legacy workflow also uploaded goldens after a recording failure.
  if [[ "$workflow" == store-screenshot.yml ]]; then
    filters+=(-f status=success)
  fi
  if ! runs=$(gh api --method GET --paginate \
      "repos/$GITHUB_REPOSITORY/actions/workflows/$workflow/runs" \
      "${filters[@]}" --jq '.workflow_runs[].id'); then
    continue
  fi
  while read -r run; do
    [[ -n "$run" ]] || continue
    download=$(mktemp -d "$RUNNER_TEMP/screenshot-download.XXXXXX")
    if gh run download "$run" --repo "$GITHUB_REPOSITORY" --name screenshot --dir "$download" &&
        [[ -n "$(find "$download" -type f -path '*/src/test/screenshots/*.png' -size +0c -print -quit)" ]]; then
      mv "$download" "$RUNNER_TEMP/screenshot-goldens"
      echo "Restored screenshot baseline for $base_sha from $workflow run $run."
      echo "found=true" >> "$GITHUB_OUTPUT"
      exit 0
    fi
  done <<< "$runs"
done

echo "No published screenshot baseline for $base_sha. Recording on this runner."
echo "found=false" >> "$GITHUB_OUTPUT"
