#!/usr/bin/env bash
set -euo pipefail
script_dir="$(cd "$(dirname "$0")" && pwd)"; cd "$script_dir/../.."
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
export CALLS="$work/calls"

mkdir "$work/bin"
cat > "$work/bin/bazel" <<'STUB'
#!/usr/bin/env bash
echo "bazel $1" >> "$CALLS"
[ "${FAIL:-}" != bazel ]
STUB
cat > "$work/bin/gradle-profiler" <<'STUB'
#!/usr/bin/env bash
tool=gradle; group=""; names=""
while [ $# -gt 0 ]; do
  case "$1" in
    --bazel) tool=bazel ;;
    --output-dir) output=$2 ;;
    --iterations) iterations=$2 ;;
    --group) group=$2 ;;
  esac
  names=$1
  shift
done
if [ -n "$group" ]; then
  names=$(sed -n "s/^ *$group = \[\(.*\)\]/\1/p" gradle/profiler/build-times.scenarios | tr ',' ' ')
fi
if [ "${FAIL:-}" = "$tool" ]; then exit 1; fi
mkdir -p "$output"
echo "Scenario,Tool,Tasks,Phase,Iteration,Sample,Duration,Count" > "$output/benchmark.csv"
for name in $names; do
  for (( i=1; i<=iterations; i++ )); do
    echo "$name,$tool,build,MEASURE,$i,total execution time,1000,1" >> "$output/benchmark.csv"
  done
done
STUB
chmod +x "$work/bin/bazel" "$work/bin/gradle-profiler"

expect() {
  local name=$1 want_exit=$2 want=$3 got_exit=0 got
  rm -rf "$work/output" "$CALLS"
  PATH="$work/bin:$PATH" GROUP="$4" WARMUPS=1 ITERATIONS=2 REFERENCE_COMMIT=HEAD FAIL="${5:-}" GITHUB_STEP_SUMMARY="" \
    bash scripts/ci/measure-build-times.sh "$work/output" > "$work/log" 2>&1 || got_exit=$?
  got=$(sed -n 's|^\([a-z_]*\)/median,.*|\1|p' "$work/log" | tr '\n' ' ')
  if [ "$got" != "$want" ] || [ "$got_exit" -ne "$want_exit" ]; then
    echo "FAIL $name: exit $got_exit, scenarios $got"
    cat "$work/log"
    exit 1
  fi
  echo "PASS $name"
}

gradle="ios_configuration_time ios_clean_build ios_data_api_abi ios_data_api_non_abi "
bazel="ios_clean_build_bazel ios_data_api_abi_bazel ios_data_api_non_abi_bazel "

expect "times both build systems and the fixed commit" 0 "$gradle${bazel}ios_configuration_time_reference " ios-scheduled
if [ "$(tr '\n' ' ' < "$CALLS")" != "bazel build bazel clean bazel build bazel clean bazel build " ]; then
  echo "FAIL cleans before each measured Bazel build: $(cat "$CALLS")"
  exit 1
fi
echo "PASS cleans before each measured Bazel build"
expect "keeps the Gradle times when Bazel fails" 1 "${gradle}ios_configuration_time_reference " ios-scheduled bazel
expect "keeps the Bazel times when Gradle fails" 1 "$bazel" ios-scheduled gradle
expect "times only Gradle for the Android group" 0 "clean_build configuration_time configuration_cache_reused configuration_time_reference " scheduled
