#!/usr/bin/env bash
# Runs after each CI and Bazel run, so the first of the two to finish finds no artifact of the other yet.
set -euo pipefail

sha=${1:?Usage: compare-ios-framework-headers.sh <commit>}
repo=${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}
here="$(cd "$(dirname "$0")" && pwd)"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

run_with_artifact() {
  local artifact=$1 runs
  runs=$(gh api --paginate "repos/$repo/actions/artifacts?name=$artifact&per_page=100" \
    --jq ".artifacts[] | select(.workflow_run.head_sha == \"$sha\" and (.expired | not)) | \"\\(.created_at) \\(.id) \\(.workflow_run.id)\"") || return 1
  [ -n "$runs" ] || return 0
  sort -k1,1r -k2,2nr <<< "$runs" | head -n 1 | cut -d ' ' -f 3
}

gradle_run=$(run_with_artifact gradle-ios-framework-headers)
bazel_run=$(run_with_artifact bazel-ios-framework-headers)
for side in "gradle-ios-framework-headers:$gradle_run" "bazel-ios-framework-headers:$bazel_run"; do
  if [ -z "${side#*:}" ]; then
    echo "::notice::No ${side%%:*} for $sha yet: nothing to compare"
    exit 0
  fi
done

gh run download "$gradle_run" --repo "$repo" --name gradle-ios-framework-headers --dir "$work/gradle-ios-framework-headers"
gh run download "$bazel_run" --repo "$repo" --name bazel-ios-framework-headers --dir "$work/bazel-ios-framework-headers"

gradle_commit=$(cat "$work/gradle-ios-framework-headers/commit")
bazel_commit=$(cat "$work/bazel-ios-framework-headers/commit")
if [ "$gradle_commit" != "$bazel_commit" ]; then
  echo "::notice::The newest headers come from different builds, $gradle_commit and $bazel_commit: the compare runs again when the other finishes"
  exit 0
fi

status=0
for framework in TvManiac.framework TvManiacTestTags.framework; do
  bash "$here/compare-bazel-gradle-frameworks.sh" \
    "$work/gradle-ios-framework-headers/$framework" "$work/bazel-ios-framework-headers/$framework" || status=1
done
exit $status
