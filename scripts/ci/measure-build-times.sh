#!/usr/bin/env bash
set -euo pipefail

output="${1:-${RUNNER_TEMP:-${TMPDIR:-/tmp}}/build-times}"
warmups="${WARMUPS:-2}"
iterations="${ITERATIONS:-10}"
group="${GROUP:-scheduled}"
# The configuration time of this commit, measured on the same runner, shows how fast the runner is.
# A new commit here starts the difference on the build times page from a new base.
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

gradle-profiler --benchmark \
  --project-dir . \
  --gradle-user-home "$HOME/.gradle" \
  --scenario-file gradle/profiler/build-times.scenarios \
  --output-dir "$output" \
  --csv-format long \
  --warmups "$warmups" \
  --iterations "$iterations" \
  --group "$group"

if [[ " ${scenarios[*]} " == *" configuration_time "* ]]; then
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
    configuration_time
  sed -n 's/^configuration_time,/configuration_time_reference,/p' "$output/reference/benchmark.csv" >> "$output/benchmark.csv"
  scenarios+=(configuration_time_reference)
fi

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
