#!/bin/bash
set -euo pipefail

# app.debugOnly=false as in the Fastfile: gradle.properties sets true, and BuildConfig.IS_DEBUG
# reads it into bazel/generated.MODULE.bazel. --console=plain because Metro sets
# diagnostics-render-mode to RICH on a rich console, and the checked-in options say PLAIN.
./gradlew -I bazel/tools/export_gradle_model.init.gradle bazelModel -Papp.enableIos=true \
  -Papp.debugOnly=false -Dorg.gradle.isolated-projects=false --no-configuration-cache --console=plain
python3 bazel/tools/generate_build_files.py --check
python3 bazel/tools/generate_swift_build_files.py --check
