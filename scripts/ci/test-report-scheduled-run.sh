#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/report-scheduled-run.sh"; bin=$(mktemp -d); trap 'rm -rf "$bin"' EXIT
cat > "$bin/gh" <<'STUB'
#!/usr/bin/env bash
if [ "$1 $2" = "issue close" ]; then
  echo "$1 $2 ${!#}" >> "$GH_LOG"
else
  echo "$1 $2" >> "$GH_LOG"
fi
if [ "$1 $2" = "issue list" ]; then echo "$OPEN_ISSUE"; fi
if [ "$1 $2" = "run view" ]; then
  jq -r "${!#}" <<< '{"jobs":[{"name":"check","conclusion":"success","url":"u1"},{"name":"build","conclusion":"failure","url":"u2"},{"name":"test","conclusion":"cancelled","url":"u3"}]}'
fi
if [ "$1 $2" = "issue create" ]; then echo "${!#}" > "$GH_BODY"; fi
STUB
chmod +x "$bin/gh"
export PATH="$bin:$PATH" GITHUB_WORKFLOW="Nightly" GITHUB_SERVER_URL="https://github.com" GITHUB_REPOSITORY="o/r" GITHUB_RUN_ID=1
export GITHUB_EVENT_NAME=schedule GH_BODY="$bin/body"
fail=0
expect() {
  local name="$1" needs="$2" open="$3" want="$4" got
  export GH_LOG="$bin/log" OPEN_ISSUE="$open"; : > "$GH_LOG"
  if ! bash "$script" "$needs" > /dev/null; then echo "FAIL $name: report script failed"; fail=1; return; fi
  got=$(grep -v '^issue list$' "$GH_LOG" | tr '\n' ',' )
  if [ "$got" = "$want" ]; then echo "PASS $name"; else echo "FAIL $name: got '$got', want '$want'"; fail=1; fi
}
failed='{"check":{"result":"success"},"build":{"result":"failure"}}'
passed='{"check":{"result":"success"},"build":{"result":"success"}}'
skipped='{"check":{"result":"success"},"build":{"result":"skipped"}}'
cancelled='{"build":{"result":"cancelled"}}'
expect "failure with no issue creates one" "$failed" "" "run view,label create,issue create,"
expect "failure with an issue comments on it" "$failed" 12 "run view,issue comment,"
expect "success with an issue closes it" "$passed" 12 "issue close The scheduled run passed again: https://github.com/o/r/actions/runs/1,"
expect "success with no issue does nothing" "$passed" "" ""
expect "skipped job counts as a pass" "$skipped" 12 "issue close The scheduled run passed again: https://github.com/o/r/actions/runs/1,"
expect "a timed-out job with no issue creates one" "$cancelled" "" "run view,label create,issue create,"
if grep -qF -- "- [build](u2): failure" "$GH_BODY" && grep -qF -- "- [test](u3): cancelled" "$GH_BODY" && ! grep -qF "[check]" "$GH_BODY"; then
  echo "PASS the issue lists failed and timed-out jobs"
else
  echo "FAIL the issue lists failed and timed-out jobs"; fail=1
fi
expect "a timed-out job with an issue comments on it" "$cancelled" 12 "run view,issue comment,"
export GITHUB_EVENT_NAME=workflow_dispatch
expect "manual success closes the scheduled issue" "$passed" 12 "issue close The manual run on main passed: https://github.com/o/r/actions/runs/1,"
expect "manual success without an issue does nothing" "$passed" "" ""
expect "manual failure leaves the scheduled issue alone" "$failed" 12 ""
expect "manual failure does not open an issue" "$failed" "" ""
expect "skipped manual build leaves the issue open" "$skipped" 12 ""
expect "cancelled manual build leaves the issue open" "$cancelled" 12 ""
exit $fail
