#!/usr/bin/env bash
# Run only in a clean checkout. Gradle supplies the managed device and merger.
# The full Bazel trial replaces both APKs after Gradle prepares install metadata.
set -euo pipefail

tool=${1:?Pass gradle or bazel}
apk=benchmark/build/outputs/apk/nonMinifiedRelease/benchmark-nonMinifiedRelease.apk
bazel_apk=bazel-bin/benchmark/benchmark.apk
directory=$(mktemp -d)
args=()
app=app/build/outputs/apk/nonMinifiedRelease/app-nonMinifiedRelease.apk
bazel_app=bazel-bin/bazel/android/app/profile_app.apk
restore_apks() {
  cp "$directory/original.apk" "$apk"
  if [[ -f "$directory/app.apk" ]]; then cp "$directory/app.apk" "$app"; fi
}
case "$tool" in
  gradle) ;;
  bazel|both)
    # Keep AGP's single-output metadata and make sure that packaging cannot
    # replace the APK before the managed device installs it.
    cp "$apk" "$directory/original.apk"
    trap restore_apks EXIT
    if [[ "$tool" == both ]]; then
      cp "$app" "$directory/app.apk"
      cp "$bazel_app" "$app"
      args+=(-x :app:packageNonMinifiedRelease)
    fi
    cp "$bazel_apk" "$apk"
    args+=(-x :benchmark:packageNonMinifiedRelease)
    ;;
  *) echo "Expected gradle, bazel or both" >&2; exit 2 ;;
esac

touch "$directory/start"
./gradlew :app:generateBaselineProfile -Papp.debugOnly=false \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=baselineprofile \
  -Pandroid.testoptions.manageddevices.emulator.gpu=software \
  -Pandroid.experimental.testOptions.managedDevices.emulator.showKernelLogging=true \
  -Pandroid.experimental.androidTest.numManagedDeviceShards=1 "${args[@]}"

if [[ "$tool" != gradle ]]; then
  cmp "$bazel_apk" "$apk"
  if [[ "$tool" == both ]]; then cmp "$bazel_app" "$app"; fi
fi
python3 scripts/metrics/check-profile-trial.py "$directory/start" >> "$GITHUB_STEP_SUMMARY"
