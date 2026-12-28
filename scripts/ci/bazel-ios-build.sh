#!/usr/bin/env bash
# Run the same instrumented iOS build and diagnostics in CI or on a Mac.
set -euo pipefail

usage() {
    echo "Usage: $0 build <events-dir> [bazel flags...]" >&2
    echo "       $0 measure build|test [bazel flags and targets...]" >&2
    echo "       $0 snapshot <output-dir> [bazel flags...]" >&2
    echo "       $0 headers <output-dir> [bazel flags...]" >&2
    echo "       $0 summary <events-dir> <headers-dir> [restored-cache-key]" >&2
    echo "       $0 record <events-dir> <github-event> <commit>" >&2
    exit 1
}

[[ $# -ge 2 ]] || usage
operation=$1
output=$2
shift 2
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
metrics_dir="$script_dir/../metrics"
bazel_cmd=(bazel)
if [[ -n "${BAZEL_OUTPUT_BASE:-}" ]]; then
    bazel_cmd+=("--output_base=$BAZEL_OUTPUT_BASE")
fi

case "$operation" in
    measure)
        case "$output" in build|test) ;; *) usage ;; esac
        events=$(mktemp -d)
        trap 'rm -rf "$events"' EXIT
        result=0
        "${bazel_cmd[@]}" "$output" "--build_event_json_file=$events/$output.json" "$@" || result=$?
        python3 "$metrics_dir/bazel-build-data.py" "$events" --summary-file "${GITHUB_STEP_SUMMARY:-}" \
            >/dev/null || echo "::warning::Could not summarize Bazel $output metrics"
        exit "$result"
        ;;
    build)
        mkdir -p "$output"
        "${bazel_cmd[@]}" build --config=ci \
            --remote_download_regex='.*/(TvManiac|TvManiacTestTags)\.framework/(Info\.plist|Headers/.*|Modules/.*)$' \
            "--build_event_json_file=$output/build.json" "--profile=$output/profile.gz" \
            --noslim_profile --experimental_profile_include_target_label --experimental_profile_include_primary_output \
            "$@" //ios:tv-maniac //ios:tvmaniacUITests //ios/Packages:SnapshotTests
        ;;
    snapshot)
        mkdir -p "$output"
        "${bazel_cmd[@]}" cquery --config=ci "$@" --output=files //ios/Packages:SnapshotTests.__internal__.__test_bundle \
            | grep '\.zip$' | xargs -I{} cp {} "$output/"
        test "$(find "$output" -name '*.zip' | wc -l)" -eq 1
        du -sh "$output"
        ;;
    headers)
        folders=$(mktemp)
        trap 'rm -f "$folders"' EXIT
        "${bazel_cmd[@]}" cquery --config=ci "$@" --output=files \
            'filter("(TvManiac|TvManiacTestTags)_ios_simulator_arm64$", deps(//ios:tv-maniac + //ios:tvmaniacUITests + //ios/Packages:SnapshotTests))' \
            | sed -n 's|/Info\.plist$||p' > "$folders"
        test "$(wc -l < "$folders")" -eq 2
        xargs bash "$script_dir/copy-framework-headers.sh" "$output" < "$folders"
        ;;
    summary)
        [[ $# -ge 1 ]] || usage
        mkdir -p "$output/summary"
        python3 "$metrics_dir/bazel-build-data.py" "$output" \
            --summary-file "${GITHUB_STEP_SUMMARY:-}" \
            --profile "$output/profile.gz" --actions-output "$output/summary/actions.csv" --restored-key "${2:-}" \
            --headers-dir "$1" --metadata-output "$output/summary/metadata.json" \
            > "$output/summary/metrics.csv"
        ;;
    record)
        [[ $# -eq 2 ]] || usage
        python3 "$metrics_dir/append.py" build-data/bazel-build-ios.json --event "$1" --commit "$2" \
            --metadata-json "$output/summary/metadata.json" < "$output/summary/metrics.csv"
        ;;
    *)
        usage
        ;;
esac
