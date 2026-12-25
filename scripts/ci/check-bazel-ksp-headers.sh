#!/usr/bin/env bash
# Build native KSP fixtures in both classpath modes and compare generated archives.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../.."
bazel build --config=ci --@rules_kmp//config:ksp_klib_classpath=verify \
    //bazel/rules/tests/fixtures/ksp/app:app_ios_simulator_arm64 \
    //bazel/rules/tests/fixtures/ksp/app:app_ios_arm64
