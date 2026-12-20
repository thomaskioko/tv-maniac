#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/run-bazel-snapshot-tests.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0

mkdir -p "$work/bin" "$work/developer"
cat > "$work/bin/xcode-select" <<EOF
#!/usr/bin/env bash
echo "$work/developer"
EOF
# The fake xcrun prints the log that the bundle name asks for. Flaky passes on its second attempt. Retried and Crashed
# pass on their second attempt only when it runs the tests that the run script must pick.
cat > "$work/bin/xcrun" <<'EOF'
#!/usr/bin/env bash
bundle=$(basename "${@: -1}" .xctest)
scope=${@: -2:1}
echo "env SNAPSHOT_TESTING_RECORD=$SIMCTL_CHILD_SNAPSHOT_TESTING_RECORD udid=$3"
count_file="$FAKE_COUNTS/$bundle"
count=$(( $(cat "$count_file" 2>/dev/null || echo 0) + 1 )); echo "$count" > "$count_file"
case "$bundle" in
  Passing) echo "Executed 3 tests, with 0 failures (0 unexpected) in 1.0 (1.0) seconds" ;;
  Empty) echo "Executed 0 tests, with 0 failures (0 unexpected) in 0.0 (0.0) seconds" ;;
  Crashing) echo "Executed 2 tests, with 0 failures (0 unexpected) in 1.0 (1.0) seconds"; echo "Fatal error: Unexpectedly found nil" ;;
  Failing) echo "Executed 2 tests, with 1 failure (0 unexpected) in 1.0 (1.0) seconds"; exit 1 ;;
  Silent) exit 0 ;;
  Hanging) sleep 5; echo "Executed 1 test, with 0 failures (0 unexpected) in 5.0 (5.0) seconds" ;;
  Flaky) if [ "$count" -lt 2 ]; then exit 1; fi; echo "Executed 1 test, with 0 failures (0 unexpected) in 1.0 (1.0) seconds" ;;
  Retried)
    if [ "$count" -lt 2 ]; then
      echo "Test Case '-[RetriedTests.ScreenTest test_b]' failed (0.1 seconds)."
      echo "Test Case '-[RetriedTests.ScreenTest test_a]' failed (0.1 seconds)."
      echo "Test Case '-[RetriedTests.ScreenTest test_a]' failed (0.1 seconds)."
      echo "Test Suite 'All tests' failed at 2026-12-20 18:01:58.520."
      echo "Executed 3 tests, with 3 failures (0 unexpected) in 1.0 (1.0) seconds"; exit 1
    fi
    [ "$scope" = "RetriedTests.ScreenTest/test_a,RetriedTests.ScreenTest/test_b" ] || { echo "ran $scope"; exit 1; }
    echo "Test Suite 'Selected tests' passed at 2026-12-20 18:02:58.520."
    echo "Executed 2 tests, with 0 failures (0 unexpected) in 1.0 (1.0) seconds" ;;
  Crashed)
    if [ "$count" -lt 2 ]; then
      echo "Test Case '-[CrashedTests.ScreenTest test_a]' failed (0.1 seconds)."
      echo "Test Suite 'All tests' failed at 2026-12-20 18:01:58.520."
      echo "Executed 1 test, with 1 failure (0 unexpected) in 1.0 (1.0) seconds"; echo "Fatal error: Unexpectedly found nil"; exit 1
    fi
    [ "$scope" = "All" ] || { echo "ran $scope"; exit 1; }
    echo "Executed 4 tests, with 0 failures (0 unexpected) in 1.0 (1.0) seconds" ;;
esac
EOF
chmod +x "$work/bin/xcode-select" "$work/bin/xcrun"

bundle() {
  local dir=$1 name=$2
  mkdir -p "$work/src/$name.xctest" "$dir"
  touch "$work/src/$name.xctest/$name"
  (cd "$work/src" && zip -qr "$dir/$name.__internal__.__test_bundle.zip" "$name.xctest")
}

expect() {
  local name=$1 want=$2 want_message=$3 bundles=$4
  rm -rf "$work/counts"; mkdir -p "$work/counts"
  PATH="$work/bin:$PATH" FAKE_COUNTS="$work/counts" SIMULATOR_UDID=fake-udid SNAPSHOT_TEST_TIMEOUT_SECONDS="${TIMEOUT:-300}" \
    bash "$script" "$bundles" "$work/failures" > "$work/out.txt" 2>&1
  local code=$?
  if [ "$code" = "$want" ] && grep -qF -- "$want_message" "$work/out.txt"; then
    echo "PASS $name"
  else
    echo "FAIL $name -> exit $code, want $want and '$want_message': $(tr '\n' ' ' < "$work/out.txt")"
    fail=1
  fi
}

for name in Passing Empty Crashing Failing Silent Flaky Hanging Retried Crashed; do bundle "$work/$name" "$name"; done
bundle "$work/all" Passing
bundle "$work/all" Failing
mkdir -p "$work/none" "$work/nobundle/empty"
(cd "$work/nobundle" && zip -qr "$work/nobundle/Broken.zip" empty)

expect "passes given a bundle whose tests pass" 0 "PASSED Passing (attempt 1)" "$work/Passing"
expect "runs on the simulator with record mode off given a bundle" 0 "SNAPSHOT_TESTING_RECORD=never udid=fake-udid" "$work/Passing"
expect "fails given a bundle that runs no tests" 1 "no tests were executed" "$work/Empty"
expect "fails given a log with a fatal error" 1 "test false negative" "$work/Crashing"
expect "fails after three attempts given a failing bundle" 1 "FAILED Failing (attempt 3)" "$work/Failing"
expect "fails given a run that prints no test count" 1 "no test count" "$work/Silent"
expect "passes on the second attempt given a flaky bundle" 0 "PASSED Flaky (attempt 2)" "$work/Flaky"
expect "names each failed bundle given one failing bundle of two" 1 "2 bundles, 1 failed" "$work/all"
TIMEOUT=1 expect "stops each attempt at the timeout given a bundle that hangs" 1 "FAILED Hanging (attempt 3)" "$work/Hanging"
expect "retries only the failed tests given a run that finished with failures" 0 "PASSED Retried (attempt 2)" "$work/Retried"
expect "names the tests of each attempt given a run that finished with failures" 0 "Retried, attempt 2, tests RetriedTests.ScreenTest/test_a,RetriedTests.ScreenTest/test_b" "$work/Retried"
expect "retries all tests given a run that crashed" 0 "PASSED Crashed (attempt 2)" "$work/Crashed"
TIMEOUT=1 expect "retries all tests given a run that hit the timeout" 1 "Hanging, attempt 2, tests All" "$work/Hanging"
expect "fails given a zip with no test bundle" 1 "no .xctest bundle" "$work/nobundle"
expect "fails given a directory with no bundles" 1 "no test bundles" "$work/none"

exit $fail
