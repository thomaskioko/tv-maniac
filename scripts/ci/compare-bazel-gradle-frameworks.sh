#!/usr/bin/env bash
# Compares the headers, the module map and the Info.plist of a Gradle framework with those of the
# Bazel framework, and fails on a difference. It compares no binary: the link adds paths and a build id.
# Usage: scripts/ci/compare-bazel-gradle-frameworks.sh <gradle-framework> <bazel-framework>
set -uo pipefail

gradle=$1
bazel=$2
status=0

for folder in Headers Modules; do
  diff -r "$gradle/$folder" "$bazel/$folder" || status=1
done

diff <(plutil -convert xml1 -o - "$gradle/Info.plist") <(plutil -convert xml1 -o - "$bazel/Info.plist") || status=1

if [ "$status" = 0 ]; then echo "Same headers, module map and Info.plist: $(basename "$bazel")"; fi
exit $status
