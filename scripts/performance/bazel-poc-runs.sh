#!/usr/bin/env bash
# Measures the Bazel POC workflow for a Swift-only change: waits for a run (the one that fills the
# cache), commits a change to one Swift file, starts the workflow RUNS times one after another (so
# the runs do not compete for runners), then reverts the change.
# Usage: scripts/performance/bazel-poc-runs.sh <run-id-to-wait-for> <run-list-file> [runs]
# Each run goes to the run list as "swift <n> <run-id>"; read it with bazel-poc-summary.py.
set -euo pipefail

wait_for=$1
run_list=$2
runs=${3:-5}
file=ios/Packages/Discover/Sources/Discover/DiscoverTab.swift

cd "$(git rev-parse --show-toplevel)"
gh run watch "$wait_for" --exit-status --interval 120 > /dev/null

printf '%s' '
// Bazel POC measurement: a Swift-only change.
extension DiscoverTab {
    func phase4Marker() -> Int { 1 }
}
' >> "$file"
git add "$file"
git commit -q -m "Measurement: change one Swift file in Discover"
git push -q origin bazel-ios-poc

for i in $(seq 1 "$runs"); do
  gh workflow run bazel-ios-poc.yml --ref bazel-ios-poc -f save-cache=false -f ui-tests=false
  sleep 20
  id=$(gh run list --workflow bazel-ios-poc.yml --limit 1 --json databaseId --jq '.[0].databaseId')
  echo "swift $i $id" >> "$run_list"
  gh run watch "$id" --interval 120 > /dev/null || true
done

git revert --no-commit HEAD
git commit -q -m "Undo the measurement change"
git push -q origin bazel-ios-poc
echo done >> "$run_list"
