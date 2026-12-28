#!/usr/bin/env bash
set -euo pipefail

# A check can succeed without a delivery, and the report can fail after delivery.
runs=$(gh api --paginate "repos/$GITHUB_REPOSITORY/actions/workflows/weekly-dev-build-ios.yml/runs?head_sha=$GITHUB_SHA&status=completed&per_page=100" \
  --jq '.workflow_runs[].id')
for run in $runs; do
  delivered=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$run/jobs" \
    --jq 'any(.jobs[]; .name == "distribute-testflight" and .conclusion == "success")')
  if [ "$delivered" = true ]; then
    echo "should_run=false"
    exit 0
  fi
done
echo "should_run=true"
