#!/usr/bin/env bash
# Waits until another job of this run uploads an artifact, so that a job can prepare its runner in the meantime.
# Fails when that job ends without the artifact.
#
# Usage: wait-for-artifact.sh <artifact> <job that uploads it>
set -euo pipefail

artifact=$1
job=$2
run="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"

uploaded() { [ "$(gh api "$run/artifacts?name=$artifact" --jq .total_count || true)" = 1 ]; }

until uploaded; do
  conclusion=$(gh api "$run/jobs?per_page=100" --jq ".jobs[] | select(.name == \"$job\") | .conclusion // empty" || true)
  if [ -n "$conclusion" ] && ! uploaded; then
    echo "::error::$job ended with $conclusion and no artifact $artifact"
    exit 1
  fi
  sleep "${POLL_SECONDS:-10}"
done
echo "$artifact is ready"
