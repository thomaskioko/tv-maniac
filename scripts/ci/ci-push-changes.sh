#!/usr/bin/env bash
set -euo pipefail

base="${1-}"
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)

echo "snapshot-test=true"
echo "bazel=true"
# Push builds always run. Check the whole push for inputs to each test suite.
if [ -n "$base" ] && files="$(git -c core.quotePath=false diff --name-only --no-renames "$base" HEAD -- 2>/dev/null)"; then
  "$script_dir/ci-changes.sh" <<< "$files" | grep -E '^bazel-(scripts|benchmark|metrics|config|xcode|android)='
else
  echo "bazel-scripts=true"
  echo "bazel-benchmark=true"
  echo "bazel-metrics=true"
  echo "bazel-config=true"
  echo "bazel-xcode=true"
  echo "bazel-android=true"
fi
