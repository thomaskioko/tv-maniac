#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/delete-old-bazel-caches.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
mkdir "$work/bin"
cat > "$work/bin/gh" <<'STUB'
#!/usr/bin/env bash
echo "$*" >> "$GH_LOG"
if [ "$1 $2" = "cache list" ]; then cat "$GH_LIST"; fi
STUB
chmod +x "$work/bin/gh"
export PATH="$work/bin:$PATH" GH_LOG="$work/gh.log" GH_LIST="$work/list.txt" GITHUB_REF=refs/heads/main
fail=0

expect() {
  local name=$1 want_code=$2 want_lists=$3 want_deletes=$4
  shift 4
  : > "$GH_LOG"
  printf '1 bazel-disk-frameworks-aaa\n2 bazel-disk-frameworks-bbb\n3 bazel-disk-frameworks-ccc\n' > "$GH_LIST"
  bash "$script" "$@" > "$work/out.txt" 2>&1
  local code=$? lists deletes
  lists=$(grep -c '^cache list ' "$GH_LOG")
  deletes=$(grep '^cache delete ' "$GH_LOG" | sort | tr '\n' ';')
  if [ "$code $lists $deletes" = "$want_code $want_lists $want_deletes" ]; then echo "PASS $name"; else echo "FAIL $name -> exit $code, $lists list calls, deletes '$deletes'; want $want_code, $want_lists, '$want_deletes'"; fail=1; fi
}

expect "deletes the other caches of the kept key" 0 1 "cache delete 1;cache delete 3;" bazel-disk-frameworks-bbb
if grep -q '^cache list --key bazel-disk-frameworks- --ref refs/heads/main ' "$GH_LOG"; then echo "PASS lists the caches of the prefix and the ref"; else echo "FAIL list call: $(head -1 "$GH_LOG")"; fail=1; fi
expect "deletes nothing when the kept key is absent" 1 1 "" bazel-disk-frameworks-zzz
expect "rejects an empty key" 1 0 "" ""
expect "rejects no key" 1 0 ""
expect "rejects a key of another prefix" 1 0 "" other-key-bbb
expect "rejects the prefix alone" 1 0 "" bazel-disk-frameworks-
exit $fail
