#!/usr/bin/env bash
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/gradle.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
export GITHUB_STEP_SUMMARY="$work/summary"
cat > gradlew <<'EOF'
#!/usr/bin/env bash
set -eu
test "$1" = --console=plain
test "$2" = :app:assembleRelease
test "$3" = "value with spaces"
echo 'private console details' >&2
echo '123 actionable tasks: 80 executed, 31 from cache, 12 up-to-date'
exit "${RESULT:-0}"
EOF
chmod +x gradlew

bash "$script" :app:assembleRelease "value with spaces" > log
grep -q 'private console details' log
grep -q '123 total, 31 from cache, 12 up to date' summary
grep -q 'status 0' summary
if grep -q 'private' summary; then exit 1; fi

result=0
RESULT=17 bash "$script" :app:assembleRelease "value with spaces" > log || result=$?
test "$result" = 17
grep -q 'status 17' summary
