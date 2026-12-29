#!/usr/bin/env bash
set -euo pipefail

needs="${1:?usage: report-scheduled-run.sh <the needs context as JSON>}"
# GitHub cancels a job that reaches its time limit.
result=$(jq -r 'if any(.[]; .result == "failure" or .result == "cancelled") then "failure" else "success" end' <<< "$needs")
label="scheduled-failure"
title="Scheduled run failing: $GITHUB_WORKFLOW"
run_url="$GITHUB_SERVER_URL/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"
recovery="The scheduled run passed again"

if [ "${GITHUB_EVENT_NAME:-}" = "workflow_dispatch" ]; then
  if ! jq -e 'all(.[]; .result == "success")' <<< "$needs" > /dev/null; then
    echo "The manual run did not complete every job successfully. Leaving the scheduled report alone."
    exit 0
  fi
  recovery="The manual run on main passed"
fi

open_issue=$(gh issue list --repo "$GITHUB_REPOSITORY" --label "$label" --state open \
  --search "in:title \"$title\"" --json number,title \
  --jq "map(select(.title == \"$title\")) | .[0].number // empty")

case "$result" in
  failure)
    failed_jobs=$(gh run view "$GITHUB_RUN_ID" --repo "$GITHUB_REPOSITORY" --json jobs \
      --jq '.jobs[] | select(.conclusion == "failure" or .conclusion == "cancelled") | "- [\(.name)](\(.url)): \(.conclusion)"')
    body="The scheduled run of $(date -u +%Y-%m-%d) failed: $run_url

Failed or cancelled jobs. A job that reaches its time limit is cancelled:
${failed_jobs:-- none reported}"
    if [ -n "$open_issue" ]; then
      gh issue comment "$open_issue" --repo "$GITHUB_REPOSITORY" --body "$body"
    else
      gh label create "$label" --repo "$GITHUB_REPOSITORY" --color B60205 \
        --description "A scheduled workflow is failing" --force
      gh issue create --repo "$GITHUB_REPOSITORY" --title "$title" --label "$label" --body "$body"
    fi
    ;;
  success)
    if [ -n "$open_issue" ]; then
      gh issue close "$open_issue" --repo "$GITHUB_REPOSITORY" --comment "$recovery: $run_url"
    fi
    ;;
esac
