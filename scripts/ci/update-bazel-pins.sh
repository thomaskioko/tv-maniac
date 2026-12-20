#!/bin/bash
set -euo pipefail

./scripts/ci/export-bazel-gradle-model.sh
# The first run writes a new Maven version and exits 1 until the lock has it; the run after the pin reports any other error.
python3 bazel/tools/generate_build_files.py || true
bazel run @maven//:pin
python3 bazel/tools/generate_build_files.py
python3 bazel/tools/generate_swift_build_files.py --resolve
bazel mod deps --lockfile_mode=update
