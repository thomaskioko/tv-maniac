#!/usr/bin/env bash
# Opt-in compiler frontend diagnostics; never compare these timings with normal builds.
set -euo pipefail
output=${1:?Usage: profile-swift-compiler.sh OUTPUT_DIR [bazel flags...]}
shift
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
mkdir -p "$output"
bash "$script_dir/bazel-ios-build.sh" build "$output" \
    --@rules_swift//swift:copt=-Xfrontend --@rules_swift//swift:copt=-debug-time-function-bodies \
    --@rules_swift//swift:copt=-Xfrontend --@rules_swift//swift:copt=-debug-time-expression-type-checking \
    "$@" 2>&1 | tee "$output/swift-compiler.log"
