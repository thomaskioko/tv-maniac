#!/bin/bash
# Fails when the committed Kotlin BUILD files differ from what the Gradle model gives, so that a
# Gradle change cannot break the Bazel iOS build without notice.
set -euo pipefail

# app.debugOnly=false as in the Fastfile: gradle.properties sets true, and BuildConfig.IS_DEBUG
# reads it into bazel/generated.MODULE.bazel.
./gradlew -I bazel/export_gradle_model.init.gradle bazelModel -Papp.enableIos=true \
  -Papp.debugOnly=false -Dorg.gradle.isolated-projects=false --no-configuration-cache
python3 bazel/generate_build_files.py --check
