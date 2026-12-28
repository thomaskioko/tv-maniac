#!/usr/bin/env bash
set -euo pipefail

base="${1-}"
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)

echo "snapshot-test=true"
echo "bazel-ios=true"
# Always build iOS on main. Check the full push for generator and test inputs.
if [ -n "$base" ] && changes="$(git -c core.quotePath=false diff --name-status --no-renames "$base" HEAD -- 2>/dev/null)"; then
  "$script_dir/ci-changes.sh" <<< "$changes" | grep -E '^bazel-(build-files|scripts|benchmark|metrics|config|xcode|android)='
else
  echo "bazel-scripts=true"
  echo "bazel-benchmark=true"
  echo "bazel-metrics=true"
  echo "bazel-build-files=true"
  echo "bazel-config=true"
  echo "bazel-xcode=true"
  echo "bazel-android=true"
fi
