#!/usr/bin/env bash
# Screens and their snapshot tests must not gain a path to the Kotlin framework. Names select the targets:
# *UI holds screens, *Tests holds snapshot tests, and *MappingTests holds tests of Kotlin values.
set -euo pipefail
swift='kind(swift_library, //ios/Packages/...)'
isolated="filter('UI\$', $swift) + (filter('Tests_lib\$', $swift) except filter('MappingTests_lib\$', $swift))"
for suffix in UI Tests_lib; do
    [[ -n "$(bazel query --noshow_progress "filter('$suffix\$', $swift)")" ]] || { echo "Found no $suffix targets to check" >&2; exit 1; }
done
paths=$(bazel query --noshow_progress "somepath(($isolated), //ios:TvManiac)" --output=label)
if [[ -n "$paths" ]]; then
    printf 'Screens and snapshot tests must not depend on TvManiac:\n%s\n' "$paths" >&2
    exit 1
fi
