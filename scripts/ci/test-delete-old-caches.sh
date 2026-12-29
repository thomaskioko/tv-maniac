#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/delete-old-caches.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
mkdir "$work/bin"
cat > "$work/bin/gh" <<'STUB'
#!/usr/bin/env bash
echo "$*" >> "$GH_LOG"
if [ "$1 $2" = "cache list" ]; then
  if [ "$(grep -c '^cache list ' "$GH_LOG")" = "${GH_FAIL_CALL:-0}" ]; then printf '%s' "${GH_PARTIAL:-}"; exit 1; fi
  jq_filter=
  while [ $# -gt 0 ]; do
    if [ "$1" = "--jq" ]; then jq_filter=$2; fi
    shift
  done
  if [ -n "$jq_filter" ]; then jq -r "$jq_filter" "$GH_LIST"; else cat "$GH_LIST"; fi
fi
STUB
chmod +x "$work/bin/gh"
export PATH="$work/bin:$PATH" GH_LOG="$work/gh.log" GH_LIST="$work/list.txt" GITHUB_REF=refs/heads/main
fail=0
default_list='[{"id":1,"key":"bazel-disk-frameworks-aaa"},{"id":2,"key":"bazel-disk-frameworks-bbb"},{"id":3,"key":"bazel-disk-frameworks-ccc"}]'

# A higher ID is a newer cache.
write_list() { jq 'map(. + {createdAt: "2026-12-29T10:0\(.id):00Z"})' <<< "$1" > "$GH_LIST"; }

expect() {
  local name=$1 want_code=$2 want_lists=$3 want_deletes=$4
  shift 4
  : > "$GH_LOG"
  write_list "${LIST:-$default_list}"
  bash "$script" bazel-disk-frameworks- "$@" > "$work/out.txt" 2>&1
  local code=$? lists deletes
  lists=$(grep -c '^cache list ' "$GH_LOG")
  deletes=$(grep '^cache delete ' "$GH_LOG" | sort | tr '\n' ';')
  if [ "$code $lists $deletes" = "$want_code $want_lists $want_deletes" ]; then echo "PASS $name"; else echo "FAIL $name -> exit $code, $lists list calls, deletes '$deletes'; want $want_code, $want_lists, '$want_deletes'"; fail=1; fi
}

expect "deletes the older caches" 0 1 "cache delete 1;cache delete 2;" bazel-disk-frameworks-ccc
expect "keeps a newer cache when the cleanup is late" 0 1 "cache delete 1;" bazel-disk-frameworks-bbb
if grep -q '^cache list --key bazel-disk-frameworks- --ref refs/heads/main ' "$GH_LOG"; then echo "PASS lists the caches of the prefix and the ref"; else echo "FAIL list call: $(head -1 "$GH_LOG")"; fail=1; fi
expect "deletes nothing and passes when the kept key is absent" 0 1 "" bazel-disk-frameworks-zzz
LIST='[{"id":1,"key":"bazel-disk-frameworks-aaa"},{"id":2,"key":"bazel-disk-frameworks-bbb extra"}]' expect "deletes nothing and passes when only a longer key holds the kept key" 0 1 "" bazel-disk-frameworks-bbb
LIST='[{"id":1,"key":"bazel-disk-frameworks-aaa"},{"id":3,"key":"bazel-disk-frameworks-ccc"}]' GH_FAIL_CALL=1 expect "deletes nothing when the first lookup fails" 1 1 "" bazel-disk-frameworks-bbb
GH_FAIL_CALL=1 GH_PARTIAL='[{"id":1,"key":"bazel-disk-frameworks-aaa"},{"id":2,"key":"bazel-disk-frameworks-bbb"}]' expect "deletes nothing when the lookup prints the kept key and then fails" 1 1 "" bazel-disk-frameworks-bbb
expect "rejects an empty key" 1 0 "" ""
expect "rejects no key" 1 0 ""
expect "rejects a key of another prefix" 1 0 "" other-key-bbb
expect "rejects the prefix alone" 1 0 "" bazel-disk-frameworks-
: > "$GH_LOG"
if bash "$script" "" bazel-disk-frameworks-bbb > /dev/null 2>&1 || [ -s "$GH_LOG" ]; then echo "FAIL rejects an empty prefix"; fail=1; else echo "PASS rejects an empty prefix"; fi
: > "$GH_LOG"; write_list '[{"id":6,"key":"macOS-xcode-cas-app-26.4-aaa"},{"id":7,"key":"macOS-xcode-cas-app-26.5-aaa"},{"id":8,"key":"macOS-xcode-cas-app-26.5-bbb"}]'
bash "$script" macOS-xcode-cas-app- macOS-xcode-cas-app-26.5-bbb > /dev/null 2>&1
if [ "$(grep '^cache delete ' "$GH_LOG" | sort | tr '\n' ';')" = "cache delete 6;cache delete 7;" ] && grep -q '^cache list --key macOS-xcode-cas-app- ' "$GH_LOG"; then echo "PASS deletes the older caches of another prefix and another Xcode"; else echo "FAIL another prefix: $(tr '\n' ';' < "$GH_LOG")"; fail=1; fi
exit $fail
