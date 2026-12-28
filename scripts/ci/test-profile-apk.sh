#!/usr/bin/env bash
# Run only in a clean checkout. Gradle supplies the app, device, runner arguments
# and profile merger for both checks. Neither check measures a Bazel app build.
set -euo pipefail

tool=${1:?Pass gradle or bazel}
apk=benchmark/build/outputs/apk/nonMinifiedRelease/benchmark-nonMinifiedRelease.apk
bazel_apk=bazel-bin/benchmark/benchmark.apk
directory=$(mktemp -d)
args=()
case "$tool" in
  gradle) ;;
  bazel)
    # Keep AGP's single-output metadata and make sure that packaging cannot
    # replace the APK before the managed device installs it.
    cp "$apk" "$directory/original.apk"
    trap 'cp "$directory/original.apk" "$apk"' EXIT
    cp "$bazel_apk" "$apk"
    args+=(-x :benchmark:packageNonMinifiedRelease)
    ;;
  *) echo "Expected gradle or bazel" >&2; exit 2 ;;
esac

touch "$directory/start"
./gradlew :app:generateBaselineProfile -Papp.debugOnly=false \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=baselineprofile \
  -Pandroid.testoptions.manageddevices.emulator.gpu=software \
  -Pandroid.experimental.testOptions.managedDevices.emulator.showKernelLogging=true \
  -Pandroid.experimental.androidTest.numManagedDeviceShards=1 "${args[@]}"

if [[ "$tool" == bazel ]]; then
  cmp "$bazel_apk" "$apk"
fi
python3 scripts/metrics/check-profile-trial.py "$directory/start" >> "$GITHUB_STEP_SUMMARY"
