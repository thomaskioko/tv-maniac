#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-renovate-screenshots.sh"
bin=$(mktemp -d)
trap 'rm -rf "$bin"' EXIT
cat > "$bin/gh" <<'STUB'
#!/usr/bin/env bash
[ -z "${GH_FAILS:-}" ] || exit 1
case "$*" in
  *actions/runs/9*) response='{"created_at":"2026-12-29T10:00:00Z"}' ;;
  *issues/7/events*) response="$EVENTS" ;;
  *) exit 1 ;;
esac
jq -r "${!#}" <<< "$response"
STUB
chmod +x "$bin/gh"
export PATH="$bin:$PATH" GITHUB_REPOSITORY=o/r GITHUB_RUN_ID=9 GITHUB_RUN_ATTEMPT=2

fail=0
event() { printf '{"event":"%s","created_at":"2026-12-29T%s:00Z","label":{"name":"%s"}}' "$1" "$2" "${3:-screenshots-approved}"; }
expect() {
  local name="$1" events="$2" want="$3" got=0
  EVENTS="[$events]" bash "$script" 7 > /dev/null 2>&1 || got=1
  if [ "$got" = "$want" ]; then echo "PASS $name"; else echo "FAIL $name: got $got, want $want"; fail=1; fi
}
expect "an update with no approval fails" "" 1
expect "an approval after the run started passes" "$(event labeled 11:00)" 0
GITHUB_RUN_ATTEMPT=1 expect "an approval before the first report fails" "$(event labeled 11:00)" 1
expect "a re-run after a new push needs a new approval" "$(event labeled 09:00)" 1
expect "a renewed approval passes" "$(event labeled 09:00),$(event unlabeled 11:00),$(event labeled 11:01)" 0
expect "a removed approval fails" "$(event labeled 11:00),$(event unlabeled 11:01)" 1
expect "a similar label is no approval" "$(event labeled 11:00 screenshots-approved-later)" 1
expect "another event is no approval" '{"event":"closed","created_at":"2026-12-29T11:00:00Z"}' 1
GH_FAILS=1 expect "a failed lookup fails" "$(event labeled 11:00)" 1
exit $fail
