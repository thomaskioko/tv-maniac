#!/usr/bin/env bash
# Measures the Bazel POC workflow on a pull request with a Swift-only or a Kotlin change. The branch
# bazel-ios-poc takes the place of main, so the pull request goes into it and only restores the
# caches that the branch saved. Waits for a run (the one that fills the cache), opens a draft pull
# request with a change to one Swift or Kotlin file, then pushes an empty commit RUNS - 1 times, one run after
# another (so the runs do not compete for runners). Each run builds the change again, because a pull
# request saves no cache. Closes the pull request at the end; the measurement branch stays.
# Usage: scripts/performance/bazel-poc-runs.sh <run-id-to-wait-for> <run-list-file> [runs] [swift|kotlin]
# Each run goes to the run list as "<scenario> <n> <run-id>"; read it with bazel-poc-summary.py.
set -euo pipefail

wait_for=$1
run_list=$2
runs=${3:-5}
scenario=${4:-swift}
branch="bazel-poc-measure-$(date -u +%m%d%H%M)"

cd "$(git rev-parse --show-toplevel)"
gh run watch "$wait_for" --exit-status --interval 120 > /dev/null

git switch -q -c "$branch" origin/bazel-ios-poc
if [ "$scenario" = kotlin ]; then
  # A private change in a leaf module: the framework links again, and nothing in ios/ changes.
  file=features/discover/presenter/src/commonMain/kotlin/com/thomaskioko/tvmaniac/discover/presenter/DiscoverShowsMapper.kt
  printf '%s' '
// Bazel POC measurement: a Kotlin change.
@Suppress("unused")
private fun measurementMarker(): Int = 1
' >> "$file"
else
  file=ios/Packages/Discover/Sources/Discover/DiscoverTab.swift
  printf '%s' '
// Bazel POC measurement: a Swift-only change.
extension DiscoverTab {
    func measurementMarker() -> Int { 1 }
}
' >> "$file"
fi
git add "$file"
git commit -q -m "Measurement: change one $scenario file in Discover"
git push -q -u origin "$branch"
gh pr create --draft --base bazel-ios-poc --head "$branch" \
  --title "Measurement: a $scenario change" \
  --body "Measures the Bazel POC jobs on a pull request. Not for merge."

for i in $(seq 1 "$runs"); do
  if [ "$i" -gt 1 ]; then
    git commit -q --allow-empty -m "Measurement: run $i"
    git push -q origin "$branch"
  fi
  sha=$(git rev-parse HEAD)
  id=""
  while [ -z "$id" ]; do
    sleep 20
    id=$(gh run list --workflow bazel-ios-poc.yml --event pull_request --commit "$sha" \
      --json databaseId --jq '.[0].databaseId // empty')
  done
  echo "$scenario $i $id" >> "$run_list"
  gh run watch "$id" --interval 120 > /dev/null || true
done

gh pr close "$branch" --comment "Measurement done: $(tr '\n' ' ' < "$run_list")"
git switch -q bazel-ios-poc
echo "done" >> "$run_list"
