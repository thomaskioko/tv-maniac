#!/usr/bin/env bash
#
# Reports the app that `bazel build -c opt --apple_generate_dsym //ios:tv-maniac` built: the .ipa
# size, its largest files, and the dSYMs.
#
# Usage: ./scripts/ci/bazel-release-build-report.sh [report]
set -euo pipefail

report="${1:-release-build.txt}"
ipa="$(bazel cquery -c opt --apple_generate_dsym --output=files //ios:tv-maniac 2>/dev/null | grep '\.ipa$')"
dsyms="$(dirname "$ipa")"

{
  echo "ipa: $(stat -f %z "$ipa") bytes"
  echo
  echo "Largest files in the ipa (bytes):"
  unzip -l "$ipa" | awk '$1 ~ /^[0-9]+$/ && NF >= 4 { print $1, $4 }' | sort -rn | head -10
  echo
  echo "dSYMs:"
  find "$dsyms" -maxdepth 1 -name '*.dSYM' -exec basename {} \; | sort
} | tee "$report"

if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  {
    echo "## Release build (Bazel, -c opt, iosSimulatorArm64)"
    echo '```'
    cat "$report"
    echo '```'
  } >> "$GITHUB_STEP_SUMMARY"
fi
