#!/bin/bash
# A cache saved for each commit would fill the 10 GB limit that the repository shares with every other cache.
set -euo pipefail

prefix=${1:-}
export KEEP=${2:-}

if [ -z "$prefix" ]; then
  echo "Usage: delete-old-caches.sh <key prefix> <key to keep>" >&2
  exit 1
fi

case "$KEEP" in
  "$prefix"?*) ;;
  *) echo "The key to keep must start with $prefix and name a commit, not '$KEEP'" >&2; exit 1 ;;
esac

caches=$(gh cache list --key "$prefix" --ref "$GITHUB_REF" --limit 1000 --json id,key,createdAt)

count=$(jq '[.[] | select(.key == env.KEEP)] | length' <<< "$caches")
if [ "$count" = 0 ]; then
  echo "::warning::The cache $KEEP is not listed yet: deleting nothing"
  exit 0
fi

# A cleanup can start after a newer run has saved its cache.
ids=$(jq -r '(map(select(.key == env.KEEP).createdAt) | max) as $kept | .[] | select(.key != env.KEEP and .createdAt < $kept) | .id' <<< "$caches")
for id in $ids; do
  gh cache delete "$id"
done
