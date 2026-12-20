#!/usr/bin/env bash
set -uo pipefail

branch="${1:-}"
expected="${2:-}"
if [ -z "$branch" ] || [ -z "$expected" ]; then
  echo "Usage: check-bazel-branch-head.sh <branch> <expected sha>" >&2
  exit 2
fi

listing="$(git ls-remote --exit-code origin "refs/heads/${branch}")"
status=$?
if [ "$status" != 0 ] && [ "$status" != 2 ]; then
  exit 2
fi

found="$(awk -v ref="refs/heads/${branch}" '$2 == ref { print $1 }' <<< "$listing")"
if [ -z "$found" ]; then
  echo "::notice::The branch ${branch} is gone from origin, so the pins were not pushed."
  exit 1
fi
if [ "$found" != "$expected" ]; then
  echo "::notice::The branch ${branch} is at ${found}, not at ${expected}, so the pins were not pushed."
  exit 1
fi
