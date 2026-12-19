#!/bin/bash
# A cache saved for each commit would fill the 10 GB limit that the repository shares with the Gradle caches.
set -euo pipefail

prefix=bazel-disk-frameworks-
export KEEP=${1:-}

case "$KEEP" in
  "$prefix"?*) ;;
  *) echo "The key to keep must start with $prefix and name a commit, not '$KEEP'" >&2; exit 1 ;;
esac

caches=$(gh cache list --key "$prefix" --ref "$GITHUB_REF" --limit 100 --json id,key)

count=$(jq '[.[] | select(.key == env.KEEP)] | length' <<< "$caches")
if [ "$count" = 0 ]; then
  echo "The cache $KEEP is not saved: deleting nothing" >&2
  exit 1
fi

ids=$(jq -r '.[] | select(.key != env.KEEP) | .id' <<< "$caches")
for id in $ids; do
  gh cache delete "$id"
done
