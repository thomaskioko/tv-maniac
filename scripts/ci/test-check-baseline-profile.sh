#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-baseline-profile.sh"; repo=$(mktemp -d); trap 'rm -rf "$repo"' EXIT; cd "$repo" || exit 1
unset GITHUB_OUTPUT GITHUB_STEP_SUMMARY
git init -q; git config user.email t@t; git config user.name t; git config commit.gpgsign false; git config core.hooksPath /dev/null
seq 1 100 > profile.txt
git add profile.txt; git commit -qm base
fail=0
expect() {
  local want="$1" lines="$2"; local got
  seq 1 "$lines" > profile.txt
  bash "$script" profile.txt > /dev/null 2>&1; got=$?
  if [ "$got" = "$want" ]; then echo "PASS $lines rules -> $got"; else echo "FAIL $lines rules -> $got, want $want"; fail=1; fi
}
expect 0 100
expect 0 120
expect 0 90
expect 1 89
expect 1 50
output=$(mktemp); seq 1 95 > profile.txt
GITHUB_OUTPUT="$output" bash "$script" profile.txt > /dev/null
if grep -qx 'new_rules=95' "$output" && grep -qx 'old_rules=100' "$output"; then echo "PASS outputs"; else echo "FAIL outputs: $(cat "$output")"; fail=1; fi
rm -f "$output"
exit $fail
