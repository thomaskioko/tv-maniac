#!/usr/bin/env bash
# Check repository-level Bazel dependencies (not action cache hit rates).
# Run from any checkout root; preserve this script to compare older commits.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
mode=${1:-check}
case "$mode" in check|report) ;; *) echo "Usage: $0 [check|report]" >&2; exit 1;; esac
query() {
    bazel query --config=ci --noimplicit_deps --notool_deps --output=label "$1"
}

for platform in ios_simulator_arm64 ios_arm64; do
    db="//data/database/sqldelight:sqldelight_$platform"
    if [[ "$mode" == report ]]; then
        # These are possible reverse dependencies, not actions executed in a build.
        echo "=== $platform: application Kotlin targets with a database dependency ==="
        query "filter(\"_$platform$\", rdeps(deps(//ios:tv-maniac + //ios:tvmaniacUITests + //ios/Packages:SnapshotTests), $db))" | grep '^//' | sort
        continue
    fi
    protected="//data/genre/api:api_$platform //domain/genre:genre_$platform //features/genre-shows/presenter:presenter_$platform //data/show-model/api:api_$platform"
    paths=$(query "somepath(set($protected), $db)")
    if [[ -n "$paths" ]]; then
        printf 'SQLDelight leaked into the Genre API/presenter graph (%s):\n%s\n' "$platform" "$paths" >&2
        exit 1
    fi
    # Positive control: the implementation should still use the same database.
    paths=$(query "somepath(//data/genre/implementation:implementation_$platform, $db)")
    [[ -n "$paths" ]] || { echo "Expected Genre implementation -> SQLDelight path ($platform)" >&2; exit 1; }
    echo "Genre database boundary verified ($platform)"
done
