#!/usr/bin/env bash
set -euo pipefail
script_dir="$(cd "$(dirname "$0")" && pwd)"; cd "$script_dir/../.."
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
export CALLS="$work/calls"

mkdir "$work/bin"
cat > "$work/bin/bazel" <<'STUB'
#!/usr/bin/env bash
echo "bazel $1" >> "$CALLS"
[ "${FAIL:-}" != bazel ] && [ "${FAIL:-}" != "bazel after $(wc -l < "$CALLS" | tr -d ' ') calls" ]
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
    --project-dir) project=$2 ;;
  esac
  names=$1
  shift
done
if [ -n "$group" ]; then
  names=$(sed -n "s/^ *$group = \[\(.*\)\]/\1/p" gradle/profiler/build-times.scenarios | tr ',' ' ')
fi
if [ "${FAIL:-}" = "$tool" ]; then exit 1; fi
if [ -z "$group" ]; then git -C "$project" rev-parse HEAD > "$CALLS.reference"; fi
mkdir -p "$output"
echo "Scenario,Tool,Tasks,Phase,Iteration,Sample,Duration,Count" > "$output/benchmark.csv"
for name in $names; do
  for (( i=1; i<=iterations; i++ )); do
    echo "$name,$tool,build,MEASURE,$i,total execution time,1000,1" >> "$output/benchmark.csv"
  done
  if [ "${FAIL:-}" = "$tool after $name" ]; then exit 1; fi
done
[ "${FAIL:-}" != "$tool ${group:-reference} report" ]
STUB
chmod +x "$work/bin/bazel" "$work/bin/gradle-profiler"

expect() {
  local name=$1 want_exit=$2 want=$3 got_exit=0 got
  if [ -z "${KEEP_OUTPUT:-}" ]; then rm -rf "$work/output"; fi
  rm -f "$CALLS"
  PATH="$work/bin:$PATH" GROUP="$4" WARMUPS=1 ITERATIONS=2 REFERENCE_COMMIT="${6:-HEAD}" FAIL="${5:-}" GITHUB_STEP_SUMMARY="" \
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
expect "leaves out a scenario with some of its builds" 1 "${gradle}ios_configuration_time_reference " \
  ios-scheduled "bazel after 5 calls"
expect "keeps complete scenarios when the fixed commit is missing" 1 "$gradle" ios-scheduled "bazel after 5 calls" no-such-commit
if grep -q "^ios_clean_build_bazel," "$work/output/complete.csv"; then
  echo "FAIL records only complete scenarios"
  exit 1
fi
echo "PASS records only complete scenarios"
expect "fails and keeps the times when the profiler fails at its end" 1 "$gradle${bazel}ios_configuration_time_reference " \
  ios-scheduled "bazel ios-bazel report"
fixed_commit=$(git -c user.name=test -c user.email=test@example.com commit-tree 'HEAD^{tree}' -m "Fixed commit" < /dev/null)
expect "accepts another fixed commit" 0 "$gradle${bazel}ios_configuration_time_reference " ios-scheduled "" "$fixed_commit"
if [ "$(cat "$CALLS.reference")" != "$fixed_commit" ]; then
  echo "FAIL measures the fixed commit"
  exit 1
fi
echo "PASS measures the fixed commit"
expect "fails and keeps the times when Gradle fails at its end" 1 "$gradle${bazel}ios_configuration_time_reference " \
  ios-scheduled "gradle ios-scheduled report"
expect "keeps a complete Bazel edit when the next one fails" 1 \
  "${gradle}ios_clean_build_bazel ios_data_api_abi_bazel ios_configuration_time_reference " ios-scheduled "bazel after ios_data_api_abi"
expect "times everything before a second run" 0 "$gradle${bazel}ios_configuration_time_reference " ios-scheduled
KEEP_OUTPUT=1 expect "uses no times of an earlier run" 1 "$gradle" ios-scheduled bazel no-such-commit

# A step timeout stops the script at any point, so nothing after the last finished scenario has run.
rm -rf "$work/output"
mkdir -p "$work/output/bazel"
header="Scenario,Tool,Tasks,Phase,Iteration,Sample,Duration,Count"
row() { for i in 1 2; do echo "$1,x,build,MEASURE,$i,total execution time,1000,1"; done; }
{ echo "$header"; row ios_configuration_time; row ios_clean_build | head -1; } > "$work/output/benchmark.csv"
row ios_clean_build_bazel > "$work/output/bazel-clean.csv"
{ echo "$header"; row ios_data_api_abi; } > "$work/output/bazel/benchmark.csv"
COLLECT=1 KEEP_OUTPUT=1 expect "keeps the finished scenarios after a timeout" 1 \
  "ios_configuration_time ios_clean_build_bazel ios_data_api_abi_bazel " ios-scheduled
if [ -e "$CALLS" ]; then
  echo "FAIL collects without another build"
  exit 1
fi
echo "PASS collects without another build"
