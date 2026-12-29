#!/bin/bash
# Gradle names its caches after their content, so each dependency update on main leaves the old ones behind.
# Linux and macOS share the names, and only the cache version tells them apart.
set -euo pipefail

caches=$(gh api --paginate "repos/$GITHUB_REPOSITORY/actions/caches?key=gradle-&ref=$GITHUB_REF&per_page=100" --jq '.actions_caches[]')

ids=$(jq -rs 'group_by([.version, (.key | sub("-[0-9a-f]{32,40}$"; ""))])[] | sort_by(.created_at) | .[:-1][] | .id' <<< "$caches")
for id in $ids; do
  gh cache delete "$id"
done
