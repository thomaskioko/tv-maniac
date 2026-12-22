#!/usr/bin/env bash
# Runs the snapshot test bundles that bazel-build-ios built, without Bazel, on the booted simulator
# SIMULATOR_UDID. rules_apple has no build-for-testing mode (bazelbuild/rules_apple#1922), so this does
# what its ios_xctestrun_runner.template.sh (5.5.0) does for a test with no test host: unzip the bundle,
# run it with xctest through simctl spawn, then fail on a log with no tests or a Fatal error.
# Each bundle gets 3 attempts and 900 s for each. As in the snapshot_tests lane (-retry-tests-on-failure), attempts 2 and 3 run
# only the tests that failed, as Module.Class/test; after a crash or a run that did not finish, they run all of them.
#
# Usage: run-bazel-snapshot-tests.sh <directory of the bundle zips> <directory for failed snapshots>
set -euo pipefail

bundles=$1
failures=$(mkdir -p "$2" && cd "$2" && pwd)
: "${SIMULATOR_UDID:?Set SIMULATOR_UDID to the booted simulator}"
attempts=${SNAPSHOT_TEST_ATTEMPTS:-3}
timeout_seconds=${SNAPSHOT_TEST_TIMEOUT_SECONDS:-900}

platform="$(xcode-select -p)/Platforms/iPhoneSimulator.platform/Developer"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

crashed_log() {
  grep -q -e "^Fatal error:" -e "^.*:[0-9]\+:\sFatal error:" -e "^libc++abi.dylib: terminating with uncaught exception" "$1"
}

passed_log() {
  local log=$1 count
  count=$(grep -e "Executed [[:digit:]]\{1,\} test.*," "$log" | tail -n1 || true)
  [ -n "$count" ] || { echo "error: no test count in the log" >&2; return 1; }
  if grep -q "Executed 0 tests, with 0 failures" <<< "$count"; then
    echo "error: no tests were executed" >&2
    return 1
  fi
  if crashed_log "$log"; then
    echo "error: log contained test false negative" >&2
    return 1
  fi
}

failed_tests() {
  local log=$1
  grep -q -E "^Test Suite '(All|Selected) tests' (passed|failed)" "$log" || return 0
  crashed_log "$log" && return 0
  sed -n "s/^Test Case '-\[\([^ ]*\) \([^]]*\)\]' failed .*/\1\/\2/p" "$log" | sort -u | paste -sd , -
}

run_bundle() {
  local zip=$1 name dir bundle attempt log scope=All
  dir="$work/$(basename "$zip" .zip)"
  mkdir -p "$dir"
  unzip -qq -o -d "$dir" "$zip"
  bundle=$(find "$dir" -maxdepth 1 -name '*.xctest' -print -quit)
  [ -n "$bundle" ] || { echo "error: no .xctest bundle in $zip" >&2; return 1; }
  name=$(basename "$bundle" .xctest)
  for attempt in $(seq 1 "$attempts"); do
    log="$dir/attempt-$attempt.log"
    echo "::group::$name, attempt $attempt, tests $scope"
    if SIMCTL_CHILD_DYLD_LIBRARY_PATH="$platform/usr/lib" \
      SIMCTL_CHILD_DYLD_FALLBACK_FRAMEWORK_PATH="$platform/Library/Frameworks" \
      SIMCTL_CHILD_SNAPSHOT_SOURCE_ROOT="$PWD" \
      SIMCTL_CHILD_SNAPSHOT_TESTING_RECORD=never \
      SIMCTL_CHILD_SNAPSHOT_ARTIFACTS="$failures" \
      SIMCTL_CHILD_CI=true \
      perl -e 'alarm shift; exec @ARGV' "$timeout_seconds" \
      xcrun simctl spawn "$SIMULATOR_UDID" "$platform/Library/Xcode/Agents/xctest" -XCTest "$scope" "$bundle" \
      2>&1 | tee "$log" && passed_log "$log"; then
      echo "::endgroup::"
      echo "PASSED $name (attempt $attempt)"
      return 0
    fi
    echo "::endgroup::"
    echo "FAILED $name (attempt $attempt)"
    scope=$(failed_tests "$log")
    scope=${scope:-All}
  done
  return 1
}

shopt -s nullglob
zips=("$bundles"/*.zip)
[ ${#zips[@]} -gt 0 ] || { echo "error: no test bundles in $bundles" >&2; exit 1; }

failed=()
for zip in "${zips[@]}"; do
  run_bundle "$zip" || failed+=("$(basename "$zip")")
done

echo "${#zips[@]} bundles, ${#failed[@]} failed"
if [ ${#failed[@]} -gt 0 ]; then
  printf 'FAILED %s\n' "${failed[@]}"
  exit 1
fi
