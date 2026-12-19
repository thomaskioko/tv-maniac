#!/usr/bin/env bash
# Runs after each CI and Bazel run, so the first of the two to finish finds the other still running.
set -euo pipefail

sha=${1:?Usage: compare-ios-framework-headers.sh <commit>}
repo=${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}
here="$(cd "$(dirname "$0")" && pwd)"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

completed_run_with() {
  local workflow=$1 artifact=$2 run status
  read -r run status <<< "$(gh run list --repo "$repo" --workflow "$workflow" --commit "$sha" --limit 1 \
    --json databaseId,status --jq '.[0] | "\(.databaseId) \(.status)"')"
  if [ -z "$run" ] || [ "$run" = "null" ]; then
    echo "::notice::No $workflow run for $sha: nothing to compare" >&2; return 1
  fi
  if [ "$status" != "completed" ]; then
    echo "::notice::$workflow run $run is $status: the compare runs again when it finishes" >&2; return 1
  fi
  if [ -z "$(gh api "repos/$repo/actions/runs/$run/artifacts" \
      --jq ".artifacts[] | select(.name == \"$artifact\" and (.expired | not)) | .name")" ]; then
    echo "::notice::$workflow run $run has no $artifact: nothing to compare" >&2; return 1
  fi
  echo "$run"
}

gradle_run=$(completed_run_with ci.yml gradle-ios-framework-headers) || exit 0
bazel_run=$(completed_run_with bazel.yml bazel-ios-framework-headers) || exit 0
gh run download "$gradle_run" --repo "$repo" --name gradle-ios-framework-headers --dir "$work/gradle-ios-framework-headers"
gh run download "$bazel_run" --repo "$repo" --name bazel-ios-framework-headers --dir "$work/bazel-ios-framework-headers"

status=0
for framework in TvManiac.framework TvManiacTestTags.framework; do
  bash "$here/compare-bazel-gradle-frameworks.sh" \
    "$work/gradle-ios-framework-headers/$framework" "$work/bazel-ios-framework-headers/$framework" || status=1
done
exit $status
