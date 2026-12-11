#!/usr/bin/env bash
#
# Times the Bazel build of the Kotlin framework for an iOS scenario group of
# gradle/profiler/build-times.scenarios, so that the times compare with gradle-profiler's.
# The ios groups build the framework only (embedAndSignAppleFrameworkForXcode), and so does this.
#
#   GROUP=ios-scheduled    ios_clean_build: bazel clean, then a build with no disk cache.
#   GROUP=ios-incremental  each ABI and non-ABI change of the group, on a warm build.
#
# Usage: GROUP=ios-incremental ITERATIONS=1 ./scripts/ci/measure-bazel-build-times.sh [report.csv]
set -euo pipefail

report="${1:-bazel-build-times.csv}"
group="${GROUP:-ios-scheduled}"
iterations="${ITERATIONS:-1}"
target=//ios-framework:TvManiac
scenario_file=gradle/profiler/build-times.scenarios

read -r -a scenarios <<< "$(sed -n "s/^ *$group = \[\(.*\)\]/\1/p" "$scenario_file" | tr -d '"' | tr ',' ' ')"
if [ "${#scenarios[@]}" -eq 0 ]; then
  echo "No scenario group named $group in $scenario_file" >&2
  exit 1
fi

changed=""
trap '[ -z "$changed" ] || git checkout -- "$changed"' EXIT

timed_build() {
  local start=$SECONDS
  bazel build "$@" "$target" >&2
  echo $((SECONDS - start))
}

echo "scenario,iteration,seconds" > "$report"
warm=0
for scenario in "${scenarios[@]}"; do
  if [ "$scenario" = ios_clean_build ]; then
    for i in $(seq "$iterations"); do
      bazel clean >&2
      echo "$scenario,$i,$(timed_build --disk_cache=)" >> "$report"
    done
    continue
  fi

  # The change and its file, from the scenario's "apply-abi-change-to = ..." line.
  read -r kind file <<< "$(sed -n "/^$scenario = /,/^}/s/.*apply-\(.*\)-change-to = \"\(.*\)\"/\1 \2/p" "$scenario_file")"
  if [ -z "$file" ]; then
    echo "No change in scenario $scenario" >&2
    exit 1
  fi
  if [ "$warm" -eq 0 ]; then
    bazel build "$target" >&2
    warm=1
  fi
  for i in $(seq "$iterations"); do
    changed="$file"
    # A new name each time, so that no iteration hits the cache of the one before.
    if [ "$kind" = abi ]; then
      printf '\npublic fun bazelBuildTimes%s() {}\n' "$i" >> "$file"
    else
      printf '\n@Suppress("unused")\nprivate fun bazelBuildTimes%s() {}\n' "$i" >> "$file"
    fi
    echo "$scenario,$i,$(timed_build)" >> "$report"
    git checkout -- "$file"
    changed=""
    # Back to the warm state: every action of the first build is in the action cache.
    bazel build "$target" >&2
  done
done

cat "$report"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## Bazel build times ($group, $target)"
    echo '```'
    cat "$report"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi
