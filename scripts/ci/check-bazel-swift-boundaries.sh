#!/usr/bin/env bash
# Swift-only targets must not gain a path to the Kotlin framework.
set -euo pipefail
isolated='//ios/Packages/CoreKit:CoreKit'
paths=$(bazel query --noshow_progress "somepath($isolated, //ios:TvManiac)" --output=label)
if [[ -n "$paths" ]]; then
    printf 'Swift-only targets must not depend on TvManiac:\n%s\n' "$paths" >&2
    exit 1
fi
