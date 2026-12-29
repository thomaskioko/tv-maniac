#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-renovate-screenshots.sh"
bin=$(mktemp -d)
trap 'rm -rf "$bin"' EXIT
cat > "$bin/gh" <<'STUB'
#!/usr/bin/env bash
[ -z "${GH_FAILS:-}" ] || exit 1
printf '%s\n' "$LABELS"
STUB
chmod +x "$bin/gh"
export PATH="$bin:$PATH" GITHUB_REPOSITORY=o/r

fail=0
expect() {
  local name="$1" attempt="$2" labels="$3" want="$4" got=0
  GITHUB_RUN_ATTEMPT="$attempt" LABELS="$labels" bash "$script" 7 > /dev/null 2>&1 || got=1
  if [ "$got" = "$want" ]; then echo "PASS $name"; else echo "FAIL $name: got $got, want $want"; fail=1; fi
}
expect "a re-run with no approval fails" 2 "renovate" 1
expect "a re-run after approval passes" 2 $'renovate\nscreenshots-approved' 0
expect "a new push needs a new approval" 1 $'renovate\nscreenshots-approved' 1
expect "a similar label is no approval" 2 "screenshots-approved-later" 1
GH_FAILS=1 expect "a failed label lookup fails" 2 "screenshots-approved" 1
exit $fail
