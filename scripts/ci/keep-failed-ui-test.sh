#!/usr/bin/env bash
# The post action of the rules_apple runner of //ios:tvmaniacUITests, once for each attempt.
set -euo pipefail

if [ "$TEST_EXIT_CODE" -eq 0 ]; then
  rm -rf "$TEST_XCRESULT_BUNDLE_PATH"
  exit 0
fi

xcrun simctl spawn "$SIMULATOR_UDID" log show --last 60m --style compact --predicate 'process == "tv-maniac"' \
  > "$TEST_UNDECLARED_OUTPUTS_DIR/simulator.log"
