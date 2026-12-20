#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-bazel-branch-head.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0

git init -q --bare "$work/origin.git"
git init -q "$work/clone"
git -C "$work/clone" remote add origin "$work/origin.git"

commit() {
  git -C "$work/clone" -c user.name=test -c user.email=test@example.com -c commit.gpgsign=false commit -q --allow-empty --no-verify -m "$1"
  git -C "$work/clone" rev-parse HEAD
}

first=$(commit one)
second=$(commit two)
git -C "$work/clone" push -q origin "$first:refs/heads/renovate/pins"
git -C "$work/clone" push -q origin "$second:refs/heads/renovate/ahead"
git -C "$work/clone" push -q origin "$first:refs/heads/refs/heads/renovate/nested"

expect() {
  local name=$1 want=$2 want_message=$3
  shift 3
  (cd "$work/clone" && bash "$script" "$@") > "$work/out.txt" 2>&1
  local code=$?
  if [ "$code" = "$want" ] && { [ -z "$want_message" ] || grep -qF -- "$want_message" "$work/out.txt"; }; then
    echo "PASS $name"
  else
    echo "FAIL $name -> exit $code, want $want and '$want_message': $(tr '\n' ' ' < "$work/out.txt")"
    fail=1
  fi
}

expect "goes on given a branch at the expected commit" 0 "" renovate/pins "$first"
expect "stops given a branch that was rewound to the parent of the expected commit" 1 "::notice::" renovate/pins "$second"
expect "names the branch given a branch that was rewound" 1 "renovate/pins" renovate/pins "$second"
expect "stops given a branch that moved past the expected commit" 1 "::notice::" renovate/ahead "$first"
expect "stops given a branch that was deleted" 1 "::notice::The branch renovate/gone" renovate/gone "$first"
expect "stops given only a ref that ends like the branch" 1 "::notice::" renovate/nested "$first"
expect "refuses a call without a commit" 2 "Usage" renovate/pins
expect "refuses a call without arguments" 2 "Usage"

git -C "$work/clone" remote set-url origin "$work/missing.git"
expect "fails given an origin that cannot be read" 2 "" renovate/pins "$first"

exit $fail
