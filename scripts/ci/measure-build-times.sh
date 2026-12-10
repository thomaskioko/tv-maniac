#!/usr/bin/env bash
set -euo pipefail

output="${1:-${RUNNER_TEMP:-${TMPDIR:-/tmp}}/build-times}"
warmups="${WARMUPS:-2}"
iterations="${ITERATIONS:-10}"
group="${GROUP:-scheduled}"

read -r -a scenarios <<< "$(sed -n "s/^ *$group = \[\(.*\)\]/\1/p" gradle/profiler/build-times.scenarios | tr -d '"' | tr ',' ' ')"
if [ "${#scenarios[@]}" -eq 0 ]; then
  echo "No scenario group named $group in gradle/profiler/build-times.scenarios" >&2
  exit 1
fi

if [[ "$group" == ios* ]]; then
  export SDK_NAME="${SDK_NAME:-iphonesimulator}"
  export CONFIGURATION="${CONFIGURATION:-Debug}"
  export ARCHS="${ARCHS:-arm64}"
  export FRAMEWORKS_FOLDER_PATH="${FRAMEWORKS_FOLDER_PATH:-Frameworks}"
  export SCHEME_NAME="${SCHEME_NAME:-tv-maniac}"
  export BUILT_PRODUCTS_DIR="${BUILT_PRODUCTS_DIR:-$output/xcode/Build/Products/Debug-iphonesimulator}"
  export TARGET_BUILD_DIR="${TARGET_BUILD_DIR:-$BUILT_PRODUCTS_DIR}"
fi

gradle-profiler --benchmark \
  --project-dir . \
  --gradle-user-home "$HOME/.gradle" \
  --scenario-file gradle/profiler/build-times.scenarios \
  --output-dir "$output" \
  --csv-format long \
  --warmups "$warmups" \
  --iterations "$iterations" \
  --group "$group"

times=$(python3 scripts/metrics/gradle-profiler-csv.py "$output/benchmark.csv")
echo "$times"

missing=0
for scenario in "${scenarios[@]}"; do
  if ! grep -q "^$scenario/median," <<< "$times"; then
    echo "No measured builds for $scenario; see $output/profile.log" >&2
    missing=1
  fi
done

if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## Build times, $group scenarios, seconds ($iterations measured builds after $warmups warm-ups)"
    echo '```'
    echo "$times"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi

exit "$missing"
