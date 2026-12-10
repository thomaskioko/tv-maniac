#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-benchmark-count.sh"; dir=$(mktemp -d); trap 'rm -rf "$dir"' EXIT
unset GITHUB_STEP_SUMMARY
python3 -c 'import json; print(json.dumps([{"date": "d", "commit": "c", "event": "schedule", "values": {"old": 1}}, {"date": "d", "commit": "c", "event": "schedule", "values": {f"m{i}": i for i in range(100)}}]))' > "$dir/series.json"
fail=0
expect() {
  local want="$1" lines="$2" series="$3"; local got
  : > "$dir/results.csv"
  for ((i = 0; i < lines; i++)); do echo "m$i,$i" >> "$dir/results.csv"; done
  bash "$script" "$dir/results.csv" "$series" > /dev/null 2>&1; got=$?
  if [ "$got" = "$want" ]; then echo "PASS $lines values against ${series:-no series} -> $got"; else echo "FAIL $lines values against ${series:-no series} -> $got, want $want"; fail=1; fi
}
expect 0 100 "$dir/series.json"
expect 0 95 "$dir/series.json"
expect 0 90 "$dir/series.json"
expect 1 89 "$dir/series.json"
expect 0 10 ""
expect 0 10 "$dir/missing.json"
expect 1 0 ""
exit $fail
