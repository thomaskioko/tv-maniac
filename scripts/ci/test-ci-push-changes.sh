#!/usr/bin/env bash
set -euo pipefail
script="$(cd "$(dirname "$0")" && pwd)/ci-push-changes.sh"; repo=$(mktemp -d); trap 'rm -rf "$repo"' EXIT; cd "$repo" || exit 1

commit() {
  mkdir -p "$(dirname "$1")"
  echo "$RANDOM" >> "$1"
  git add . && git -c user.name=Fixture -c user.email=fixture@example.com commit -qm "$1"
}

expect() {
  local got
  got="$(bash "$script" "$3" | tr '\n' ' ')"
  if [ "$got" != "snapshot-test=true bazel=true bazel-rules=$2 " ]; then
    echo "FAIL $1: got '$got'"
    exit 1
  fi
  echo "PASS $1"
}

git init -q
commit README.md
start=$(git rev-parse HEAD)
commit bazel/rules/kmp/defs.bzl
rules=$(git rev-parse HEAD)
commit data/shows/api/src/Foo.kt

expect "skips the rules tests for a push with no rule change" false "$rules"
expect "runs the rules tests for a rule change before the last commit of a push" true "$start"
expect "runs the rules tests for an old commit that is not in the checkout" true 0000000000000000000000000000000000000000
expect "runs the rules tests for a push with no old commit" true ""
