#!/usr/bin/env bash
# Creates and starts the simulator that the rules_apple test runner reuses, by its name
# BAZEL_TEST_{device}_{os} (simulator_creator.py). On a fresh runner the runner created and
# booted it inside the first test, and the boot took up to the 300 s test timeout. Started at the
# beginning of the job, the boot runs while the cache restores and the tests build.
# Writes SIMULATOR_UDID to $GITHUB_ENV; wait with `xcrun simctl bootstatus "$SIMULATOR_UDID" -b`.
set -euo pipefail

device="iPhone 17 Pro"
os="26.5"

udid=$(xcrun simctl create "BAZEL_TEST_${device}_${os}" "$device" "com.apple.CoreSimulator.SimRuntime.iOS-${os//./-}")
echo "SIMULATOR_UDID=$udid" >> "$GITHUB_ENV"
xcrun simctl boot "$udid"
echo "Booting BAZEL_TEST_${device}_${os} ($udid)"
