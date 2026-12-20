#!/bin/bash
set -euo pipefail

./scripts/ci/export-bazel-gradle-model.sh
python3 bazel/tools/generate_build_files.py --check
python3 bazel/tools/generate_swift_build_files.py --check
