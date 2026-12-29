#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/delete-old-gradle-caches.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
mkdir "$work/bin"
cat > "$work/bin/gh" <<'STUB'
#!/usr/bin/env bash
echo "$*" >> "$GH_LOG"
if [ "$1" = "api" ]; then jq -r "${@: -1}" "$GH_LIST"; exit "${GH_FAIL:-0}"; fi
STUB
chmod +x "$work/bin/gh"
export PATH="$work/bin:$PATH" GH_LOG="$work/gh.log" GH_LIST="$work/list.json" GITHUB_REF=refs/heads/main GITHUB_REPOSITORY=owner/repo
fail=0
a=$(printf 'a%.0s' {1..32}); b=$(printf 'b%.0s' {1..32}); sha=$(printf 'c%.0s' {1..40}); newer_sha=$(printf 'd%.0s' {1..40})

expect() {
  local name=$1 want_code=$2 want_deletes=$3
  : > "$GH_LOG"
  jq -n --args '{actions_caches: [$ARGS.positional[] | split(" ") | {id: (.[0] | tonumber), version: .[1], key: .[2], created_at: "2026-12-29T10:0\(.[0]):00Z"}]}' "${@:4}" > "$GH_LIST"
  bash "$script" > "$work/out.txt" 2>&1
  local code=$? deletes
  deletes=$(grep '^cache delete ' "$GH_LOG" | sort | tr '\n' ';')
  if [ "$code $deletes" = "$want_code $want_deletes" ]; then echo "PASS $name"; else echo "FAIL $name -> exit $code, deletes '$deletes'; want $want_code, '$want_deletes'"; fail=1; fi
}

expect "keeps the newest cache, also when the list is not in order" 0 "cache delete 1;cache delete 2;" \
  "3 linux gradle-dependencies-v2-$a" "1 linux gradle-dependencies-v2-$b" "2 linux gradle-dependencies-v2-$sha"
if grep -q 'repos/owner/repo/actions/caches?key=gradle-&ref=refs/heads/main&' "$GH_LOG"; then echo "PASS lists the Gradle caches of the ref"; else echo "FAIL list call: $(head -1 "$GH_LOG")"; fail=1; fi
expect "keeps one cache for each system" 0 "" "1 mac gradle-transforms-v2-$a" "2 linux gradle-transforms-v2-$b"
expect "keeps one cache of each kind" 0 "" "1 linux gradle-transforms-v2-$a" "2 linux gradle-dependencies-v2-$b"
expect "keeps one Gradle home for each job" 0 "cache delete 1;" \
  "1 linux gradle-home-v2|Linux-X64|linux-test[$a]-$sha" "2 linux gradle-home-v2|Linux-X64|linux-test[$a]-$newer_sha" "3 linux gradle-home-v2|Linux-X64|other[$b]-$sha"
expect "keeps a key without a hash" 0 "" "1 linux gradle-new-kind" "2 linux gradle-other-kind"
expect "passes when nothing is stored" 0 ""
GH_FAIL=1 expect "deletes nothing when the list stops early" 1 "" "1 linux gradle-dependencies-v2-$a" "2 linux gradle-dependencies-v2-$b"
exit $fail
