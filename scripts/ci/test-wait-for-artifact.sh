#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/wait-for-artifact.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0

cat > "$work/gh" <<'GH'
#!/usr/bin/env bash
case "$2" in
  */artifacts*) file=artifacts ;;
  *) file=jobs ;;
esac
answer=$(head -n1 "$WORK/$file")
if [ "$(wc -l < "$WORK/$file")" -gt 1 ]; then sed 1d "$WORK/$file" > "$WORK/next" && mv "$WORK/next" "$WORK/$file"; fi
[ "$answer" != error ] || exit 1
echo "$answer"
GH
chmod +x "$work/gh"

expect() {
  local name=$1 want=$2 artifacts=$3 jobs=$4 code
  printf '%b\n' "$artifacts" > "$work/artifacts"
  printf '%b\n' "$jobs" > "$work/jobs"
  WORK=$work PATH="$work:$PATH" POLL_SECONDS=0 GITHUB_REPOSITORY=o/r GITHUB_RUN_ID=1 \
    perl -e 'alarm 10; exec @ARGV' bash "$script" bundle build > "$work/out.txt" 2>&1
  code=$?
  if [ "$code" = "$want" ]; then echo "PASS $name"; else echo "FAIL $name -> $code, want $want: $(tr '\n' ' ' < "$work/out.txt")"; fail=1; fi
}

expect "goes on given an artifact that is ready" 0 '1' ''
expect "waits given a job that still runs" 0 '0\n0\n1' ''
expect "stops given a job that failed" 1 '0' 'failure'
expect "stops given a job that was skipped" 1 '0' 'skipped'
expect "goes on given an upload just before the job ends" 0 '0\n1' 'success'
expect "waits given a request that fails" 0 'error\n1' 'error'
exit $fail
