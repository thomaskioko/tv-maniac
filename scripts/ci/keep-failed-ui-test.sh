#!/usr/bin/env bash
# The post action of the rules_apple runner of //ios:tvmaniacUITests. Adds the simulator log of the
# app to the outputs of a failed attempt, and removes the result bundle of an attempt that passes.
set -euo pipefail

if [ "$TEST_EXIT_CODE" -eq 0 ]; then
  rm -rf "$TEST_XCRESULT_BUNDLE_PATH"
  exit 0
fi

xcrun simctl spawn "$SIMULATOR_UDID" log show --last 60m --style compact --predicate 'process == "tv-maniac"' \
  > "$TEST_UNDECLARED_OUTPUTS_DIR/simulator.log"
