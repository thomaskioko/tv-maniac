#!/usr/bin/env bash
set -euo pipefail

output="${1:-${RUNNER_TEMP:-${TMPDIR:-/tmp}}/build-times}"
warmups="${WARMUPS:-2}"
iterations="${ITERATIONS:-10}"
group="${GROUP:-scheduled}"
# The configuration time of this commit, measured on the same runner, shows how fast the runner is.
# Changing this commit resets the baseline for the difference chart on Benchmarks.
reference_commit="${REFERENCE_COMMIT:-326b899dd18ea1fc343afb66d93f6f07b7b7b178}"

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

rm -f "$output/complete.csv"
failed=0
configuration=""
for scenario in "${scenarios[@]}"; do
  if [[ "$scenario" == *configuration_time ]]; then configuration=$scenario; fi
done
if [ "$group" = ios-scheduled ]; then
  scenarios+=(ios_clean_build_bazel ios_data_api_abi_bazel ios_data_api_non_abi_bazel)
fi
if [ -n "$configuration" ]; then scenarios+=("${configuration}_reference"); fi

measure_gradle() {
  gradle-profiler --benchmark \
    --project-dir . \
    --gradle-user-home "$HOME/.gradle" \
    --scenario-file gradle/profiler/build-times.scenarios \
    --output-dir "$output" \
    --csv-format long \
    --warmups "$warmups" \
    --iterations "$iterations" \
    --group "$group"
}

measure_bazel() (
  set -e
  bazel_build=(bazel build --config=ci //ios-framework:TvManiac_ios_simulator_arm64)
  for (( warmup=1; warmup<=warmups; warmup++ )); do
    "${bazel_build[@]}"
  done
  for (( iteration=1; iteration<=iterations; iteration++ )); do
    bazel clean
    start=$(python3 -c 'import time; print(time.time_ns())')
    "${bazel_build[@]}"
    end=$(python3 -c 'import time; print(time.time_ns())')
    echo "ios_clean_build_bazel,bazel,${bazel_build[*]:1},MEASURE,$iteration,total execution time,$(( (end - start) / 1000000 )),1" >> "$output/bazel-clean.csv"
  done
  gradle-profiler --benchmark --bazel \
    --project-dir . \
    --scenario-file gradle/profiler/build-times.scenarios \
    --output-dir "$output/bazel" \
    --csv-format long \
    --warmups "$warmups" \
    --iterations "$iterations" \
    --group ios-bazel
)

measure_reference() (
  set -e
  reference="$output/reference-checkout"
  git cat-file -e "$reference_commit^{commit}" 2>/dev/null || git fetch --quiet --depth 1 origin "$reference_commit"
  git worktree add --quiet --force --detach "$reference" "$reference_commit"
  trap 'git worktree remove --force "$reference"' EXIT
  gradle-profiler --benchmark \
    --project-dir "$reference" \
    --gradle-user-home "$HOME/.gradle" \
    --scenario-file gradle/profiler/build-times.scenarios \
    --output-dir "$output/reference" \
    --csv-format long \
    --warmups "$warmups" \
    --iterations "$iterations" \
    "$configuration"
)

# After a timeout, COLLECT=true keeps the finished scenarios without another build.
if [ -z "${COLLECT:-}" ]; then
  rm -f "$output/benchmark.csv" "$output/bazel-clean.csv" "$output/bazel/benchmark.csv" "$output/reference/benchmark.csv"
  measure_gradle || failed=1
  mkdir -p "$output"
  set +e
  if [ "$group" = ios-scheduled ]; then
    measure_bazel
    failed=$((failed | $?))
  fi
  if [ -n "$configuration" ]; then
    measure_reference
    failed=$((failed | $?))
  fi
  set -e
fi

results="$output/results.csv"
{
  if [ -f "$output/benchmark.csv" ]; then cat "$output/benchmark.csv"; else echo "Scenario,Tool,Tasks,Phase,Iteration,Sample,Duration,Count"; fi
  if [ -f "$output/bazel-clean.csv" ]; then cat "$output/bazel-clean.csv"; fi
  if [ -f "$output/bazel/benchmark.csv" ]; then sed -n 's/^\(ios_[a-z_]*\),/\1_bazel,/p' "$output/bazel/benchmark.csv"; fi
  if [ -f "$output/reference/benchmark.csv" ]; then sed -n "s/^$configuration,/${configuration}_reference,/p" "$output/reference/benchmark.csv"; fi
} > "$results"

head -1 "$results" > "$output/complete.csv"
for scenario in "${scenarios[@]}"; do
  measured=$(grep -c "^$scenario,.*,MEASURE,.*,total execution time," "$results" || true)
  if [ "$measured" -eq "$iterations" ]; then
    grep "^$scenario," "$results" >> "$output/complete.csv"
  else
    echo "$scenario has $measured of $iterations measured builds and is left out; see the profile.log files under $output" >&2
    failed=1
  fi
done

times=$(python3 scripts/metrics/gradle-profiler-csv.py "$output/complete.csv")
echo "$times"

if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## Build times, $group scenarios, seconds ($iterations measured builds after $warmups warm-ups)"
    echo '```'
    echo "$times"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi

exit "$failed"
