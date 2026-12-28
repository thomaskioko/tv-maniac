#!/usr/bin/env bash
# The rules_apple runner calls this after //ios:tvmaniacUITests finishes.
set -euo pipefail

# Keep the small test report on every run and diagnostics for every failure, including retries.
report="$TEST_UNDECLARED_OUTPUTS_DIR/tests.json"
if xcrun xcresulttool get test-results tests --path "$TEST_XCRESULT_BUNDLE_PATH" --compact > "$report" &&
  [ "$TEST_EXIT_CODE" -eq 0 ] &&
  jq -e 'any(.. | objects; .nodeType == "Test Case") and all(.. | objects; .result != "Failed")' "$report" >/dev/null; then
  rm -rf "$TEST_XCRESULT_BUNDLE_PATH"
  exit 0
fi

xcrun simctl spawn "$SIMULATOR_UDID" log show --last 60m --style compact --predicate 'process == "tv-maniac"' \
  > "$TEST_UNDECLARED_OUTPUTS_DIR/simulator.log"
