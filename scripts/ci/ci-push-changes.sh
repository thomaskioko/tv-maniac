#!/usr/bin/env bash
set -euo pipefail

base="${1-}"
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)

echo "snapshot-test=true"
echo "bazel=true"
if git cat-file -e "$base^{commit}" 2>/dev/null; then
  git -c core.quotePath=false diff --name-only --no-renames "$base" HEAD | "$script_dir/ci-changes.sh" | grep '^bazel-rules='
else
  echo "bazel-rules=true"
fi
