#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/report-scheduled-run.sh"; bin=$(mktemp -d); trap 'rm -rf "$bin"' EXIT
cat > "$bin/gh" <<'STUB'
#!/usr/bin/env bash
echo "$1 $2" >> "$GH_LOG"
if [ "$1 $2" = "issue list" ]; then echo "$OPEN_ISSUE"; fi
if [ "$1 $2" = "run view" ]; then echo "- [build](https://example.com/job)"; fi
STUB
chmod +x "$bin/gh"
export PATH="$bin:$PATH" GITHUB_WORKFLOW="Nightly" GITHUB_SERVER_URL="https://github.com" GITHUB_REPOSITORY="o/r" GITHUB_RUN_ID=1
fail=0
expect() {
  local name="$1" needs="$2" open="$3" want="$4" got
  export GH_LOG="$bin/log" OPEN_ISSUE="$open"; : > "$GH_LOG"
  bash "$script" "$needs" > /dev/null 2>&1
  got=$(grep -v '^issue list$' "$GH_LOG" | tr '\n' ',' )
  if [ "$got" = "$want" ]; then echo "PASS $name"; else echo "FAIL $name: got '$got', want '$want'"; fail=1; fi
}
failed='{"check":{"result":"success"},"build":{"result":"failure"}}'
passed='{"check":{"result":"success"},"build":{"result":"success"}}'
skipped='{"check":{"result":"success"},"build":{"result":"skipped"}}'
cancelled='{"build":{"result":"cancelled"}}'
expect "failure with no issue creates one" "$failed" "" "run view,label create,issue create,"
expect "failure with an issue comments on it" "$failed" 12 "run view,issue comment,"
expect "success with an issue closes it" "$passed" 12 "issue close,"
expect "success with no issue does nothing" "$passed" "" ""
expect "skipped job counts as a pass" "$skipped" 12 "issue close,"
expect "cancelled run does nothing" "$cancelled" 12 ""
exit $fail
