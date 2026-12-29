#!/usr/bin/env bash
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/trim-bazel-repository-cache.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

add() {
  mkdir -p "$work/cache/contents/$1/$2"
  echo data > "$work/cache/contents/$1/$2/file"
  touch -t "$3" "$work/cache/contents/$1/$2.recorded_inputs"
}

check() {
  if ! eval "$2"; then
    echo "FAIL $1" >&2
    exit 1
  fi
  echo "PASS $1"
}

add unused a 202601010000
add used b 202601030000
add both old 202601010000
add both new 202601030000
mkdir -p "$work/cache/content_addressable/sha256" "$work/cache/contents/_trash/c"
touch -t 202601020000 "$work/marker"
bash "$script" "$work/cache" "$work/marker"

check "removes a download that the build did not use" '[ ! -e "$work/cache/contents/unused" ]'
check "keeps a download that the build used" '[ -f "$work/cache/contents/used/b/file" ] && [ -f "$work/cache/contents/used/b.recorded_inputs" ]'
check "removes only the unused copy of a download" '[ ! -e "$work/cache/contents/both/old" ] && [ ! -e "$work/cache/contents/both/old.recorded_inputs" ] && [ -f "$work/cache/contents/both/new/file" ]'
check "removes the archives and the trash" '[ ! -e "$work/cache/content_addressable" ] && [ ! -e "$work/cache/contents/_trash" ]'
check "fails without a marker" '! bash "$script" "$work/cache" "$work/none" 2>/dev/null && [ -f "$work/cache/contents/used/b/file" ]'
