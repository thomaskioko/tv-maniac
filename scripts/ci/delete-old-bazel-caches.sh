#!/bin/bash
# A cache saved for each commit would fill the 10 GB limit that the repository shares with the Gradle caches.
set -euo pipefail

prefix=bazel-disk-frameworks-
keep=${1:-}

case "$keep" in
  "$prefix"?*) ;;
  *) echo "The key to keep must start with $prefix and name a commit, not '$keep'" >&2; exit 1 ;;
esac

caches=$(gh cache list --key "$prefix" --ref "$GITHUB_REF" --limit 100 --json id,key --jq '.[] | "\(.id) \(.key)"')

if ! awk -v keep="$keep" '$2 == keep { found = 1 } END { exit !found }' <<<"$caches"; then
  echo "The cache $keep is not saved: deleting nothing" >&2
  exit 1
fi

awk -v keep="$keep" '$2 != keep { print $1 }' <<<"$caches" |
  while read -r id; do
    gh cache delete "$id"
  done
