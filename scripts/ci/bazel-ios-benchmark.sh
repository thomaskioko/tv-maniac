#!/usr/bin/env bash
# Reusable seed and measurement commands for GitHub Actions or a local Mac.
set -euo pipefail

script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
mode=${1:?Usage: bazel-ios-benchmark.sh prepare|validate|seed|measure}
if [[ "$mode" == prepare ]]; then
    destination=${2:?Specify a destination outside the source tree}
    mkdir -p "$destination/ci" "$destination/metrics"
    cp "$script_dir"/{bazel-ios-benchmark,bazel-ios-build,copy-framework-headers}.sh "$destination/ci/"
    cp "$script_dir/../metrics/bazel-build-data.py" "$destination/metrics/"
    exit 0
fi
if [[ "$mode" == validate ]]; then
    baseline=${2:?Specify the baseline commit SHA}
    candidate=${3:?Specify the candidate commit SHA}
    [[ "$baseline" =~ ^[0-9a-f]{40}$ && "$candidate" =~ ^[0-9a-f]{40}$ ]]
    exit
fi

native_caches=${2:?Specify true or false}
case "$mode" in seed|measure) ;; *) echo "Unknown mode: $mode" >&2; exit 1;; esac
case "$native_caches" in true|false) ;; *) echo "Invalid native cache setting" >&2; exit 1;; esac

ksp_classpath=${BAZEL_BENCHMARK_KSP_CLASSPATH:-full}
case "$ksp_classpath" in full|header) ;; *) echo "Invalid KSP classpath setting" >&2; exit 1;; esac

# For local execution choose a new root for the seed and for each independent measurement.
root=${BAZEL_BENCHMARK_ROOT:-${RUNNER_TEMP:-}}
[[ -n "$root" ]] || { echo "Set BAZEL_BENCHMARK_ROOT to an isolated scratch directory" >&2; exit 1; }
mkdir -p "$root"
root=$(cd "$root" && pwd)
events="$root/bazel-benchmark-events"
cache="$root/bazel-benchmark-cache"
export BAZEL_OUTPUT_BASE="$root/bazel-benchmark-output"
[[ ! -e "$BAZEL_OUTPUT_BASE" ]] || { echo "Use a fresh benchmark output base" >&2; exit 1; }
if [[ "$mode" == measure ]]; then
    [[ -d "$cache" && -n "$(find "$cache" -type f -print -quit)" ]] || { echo "Missing seeded benchmark cache" >&2; exit 1; }
else
    [[ ! -d "$cache" || -z "$(find "$cache" -type f -print -quit)" ]] || { echo "Use an empty seed cache" >&2; exit 1; }
fi
mkdir -p "$events" "$cache"

flags=(
    "--disk_cache=$cache"
    "--@rules_kmp//config:native_caches=$native_caches"
)
# Full is the rules default, including for historical commits predating the flag.
if [[ "$ksp_classpath" == header ]]; then
    flags+=("--@rules_kmp//config:ksp_klib_classpath=header")
fi
query_flags=("${flags[@]}")
{
    git rev-parse HEAD
    bazel --version
    xcodebuild -version
    sysctl -n hw.ncpu hw.memsize
    printf 'native_caches=%s\nksp_classpath=%s\ncache_key=%s\n' "$native_caches" "$ksp_classpath" "${BENCHMARK_CACHE_KEY:-}"
} > "$events/environment.txt"

if [[ "$mode" == measure ]]; then
    # CI supplies no app properties or other repository secrets. Locally do not enable
    # this option if the build environment contains secrets.
    if [[ "${BAZEL_BENCHMARK_EXECUTION_LOG:-false}" == true ]]; then
        flags+=("--execution_log_compact_file=$events/execution.log")
    fi
fi
bash "$script_dir/bazel-ios-build.sh" build "$events" "${flags[@]}"

if [[ "$mode" == measure ]]; then
    # Do not overwrite the measured execution log with a subsequent cquery.
    bash "$script_dir/bazel-ios-build.sh" headers "$events/framework-headers" "${query_flags[@]}"
    bash "$script_dir/bazel-ios-build.sh" summary "$events" "$events/framework-headers" "${BENCHMARK_CACHE_KEY:-local-seed}"
    if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
        cat "$events/summary/metrics.csv" >> "$GITHUB_STEP_SUMMARY"
    else
        cat "$events/summary/metrics.csv"
    fi
fi
