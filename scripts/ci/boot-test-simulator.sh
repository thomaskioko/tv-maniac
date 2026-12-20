#!/usr/bin/env bash
# Starts the simulator that the rules_apple test runner reuses, by its name
# BAZEL_TEST_{device}_{os} (simulator_creator.py). Without it the runner created and booted one
# inside the first test, and the boot took up to the 300 s test timeout. It renames the simulator
# of the runner image instead of creating one: a new simulator took 3.5 min to boot on the 3-CPU
# runner, and xcodebuild starts the tests on the image simulator in about 24 s.
# Writes SIMULATOR_UDID to $GITHUB_ENV; wait with `xcrun simctl bootstatus "$SIMULATOR_UDID" -b`.
set -euo pipefail

device="iPhone 17 Pro"
os="26.5"

name="BAZEL_TEST_${device}_${os}"
runtime="com.apple.CoreSimulator.SimRuntime.iOS-${os//./-}"

udid=$(xcrun simctl list devices available -j | jq -r --arg runtime "$runtime" --arg device "$device" \
  'first(.devices[$runtime][]? | select(.name == $device) | .udid) // empty')
if [ -n "$udid" ]; then
  xcrun simctl rename "$udid" "$name"
else
  udid=$(xcrun simctl create "$name" "$device" "$runtime")
fi
echo "SIMULATOR_UDID=$udid" >> "$GITHUB_ENV"
xcrun simctl boot "$udid"
echo "Booting $name ($udid)"
