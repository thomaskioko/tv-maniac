#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-bazel-disk-cache-size.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
mkdir "$work/cache"
head -c 204800 /dev/urandom > "$work/cache/entry"
fail=0

expect() {
  local name=$1 want_code=$2 want_text=$3 want_output=$4
  shift 4
  : > "$work/github-output"
  GITHUB_OUTPUT="$work/github-output" bash "$script" "$@" > "$work/out.txt" 2>&1
  local code=$?
  if [ "$code" = "$want_code" ] && grep -q -- "$want_text" "$work/out.txt" && [ "$(cat "$work/github-output")" = "$want_output" ]; then echo "PASS $name"; else echo "FAIL $name -> exit $code, '$(cat "$work/out.txt")'; want $want_code and '$want_text'"; fail=1; fi
}

expect "saves under the limit and prints the size" 0 "Bazel disk cache: [0-9]* KB" "save=true" "$work/cache" 4096
expect "passes over the limit and says it does not save" 0 "over the 100 KB limit: not saving" "save=false" "$work/cache" 100
expect "fails when the folder is missing" 1 "" "" "$work/missing" 4096
expect "fails without arguments" 1 "" ""
exit $fail
