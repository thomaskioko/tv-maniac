#!/bin/bash
# Deletes the Bazel disk caches of this ref whose key starts with PREFIX, except KEEP. A cache saved
# for each commit would otherwise fill the 10 GB limit that the repository shares with the Gradle caches.
# Usage: scripts/ci/delete-old-bazel-caches.sh <prefix> <key-to-keep>
set -euo pipefail

prefix=$1
keep=$2

gh cache list --key "$prefix" --ref "$GITHUB_REF" --limit 100 --json id,key \
  --jq ".[] | select(.key != \"$keep\") | .id" |
  while read -r id; do
    gh cache delete "$id"
  done
