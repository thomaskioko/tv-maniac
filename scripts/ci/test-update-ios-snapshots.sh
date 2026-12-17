#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/update-ios-snapshots.sh"; bin=$(mktemp -d); trap 'rm -rf "$bin"' EXIT
cat > "$bin/git" <<'STUB'
#!/usr/bin/env bash
if [ "$1 $2 $3" = "diff --cached --quiet" ]; then exit "$STAGED"; fi
exit 0
STUB
cat > "$bin/gh" <<'STUB'
#!/usr/bin/env bash
if [ "$1 $2" = "pr view" ]; then [ -n "$PR_STATE" ] && echo "$PR_STATE"; exit 0; fi
while [ $# -gt 0 ]; do
  if [ "$1" = "--body-file" ]; then cp "$2" "$BODY"; printf '%s|body|' "$1" >> "$GH_LOG"; shift; else printf '%s|' "$1" >> "$GH_LOG"; fi
  shift
done
echo >> "$GH_LOG"
STUB
chmod +x "$bin/git" "$bin/gh"
export PATH="$bin:$PATH" GITHUB_SERVER_URL="https://github.com" GITHUB_REPOSITORY="o/r" GITHUB_RUN_ID=7
export GH_LOG="$bin/log" BODY="$bin/body"
title="test: Update the iOS snapshot baselines"
body=$'## Description\nThis PR updates the iOS snapshots that failed on `main` in [run 7](https://github.com/o/r/actions/runs/7).'
fail=0
expect() {
  local name="$1" staged="$2" state="$3" want="$4" got
  export STAGED="$staged" PR_STATE="$state"; : > "$GH_LOG"; rm -f "$BODY"
  bash "$script" > /dev/null 2>&1
  got=$(cat "$GH_LOG")
  if [ "$got" != "$want" ]; then echo "FAIL $name: got '$got', want '$want'"; fail=1; return; fi
  if [ -n "$want" ] && [ "$(cat "$BODY")" != "$body" ]; then echo "FAIL $name: body '$(cat "$BODY")'"; fail=1; return; fi
  echo "PASS $name"
}
expect "no snapshot change opens nothing" 0 "" ""
expect "a change with no pull request creates one" 1 "" "pr|create|--base|main|--head|ios-snapshot-updates|--title|$title|--body-file|body|--label|snapshots-updates|"
expect "a change with an open pull request edits it" 1 OPEN "pr|edit|ios-snapshot-updates|--title|$title|--body-file|body|--add-label|snapshots-updates|"
expect "a change with a closed pull request creates one" 1 CLOSED "pr|create|--base|main|--head|ios-snapshot-updates|--title|$title|--body-file|body|--label|snapshots-updates|"
exit $fail
