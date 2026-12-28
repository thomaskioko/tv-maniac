#!/usr/bin/env bash
# The cached trial builds an extra Kotlin class only in the job that fills the cache.
set -euo pipefail

tool=${1:?Expected gradle or bazel}
cache=${2:?Expected a benchmark cache mode}
: "${RUNNER_TEMP:?}"

case "$cache" in
  seed)
    file=benchmark/src/main/kotlin/BenchmarkCacheSeed.kt
    test ! -e "$file"
    trap 'rm -f "$file"' EXIT
    printf 'package com.thomaskioko.tvmaniac.benchmark\n\ninternal class BenchmarkCacheSeed\n' > "$file"
    ;;
  cold|restored|store|previous|both) ;;
  *) echo "Unknown cache mode $cache" >&2; exit 1 ;;
esac

case "$tool" in
  gradle)
    flag=--build-cache
    tasks=(:benchmark:assembleNonMinifiedRelease)
    if [[ $cache == both ]]; then tasks+=(:app:assembleNonMinifiedRelease); fi
    if [[ $cache == cold || $cache == both ]]; then flag=--no-build-cache; fi
    ./gradlew --console=plain --profile "$flag" -Papp.debugOnly=false \
      -Pandroid.injected.build.abi=x86_64 "${tasks[@]}" | tee "$RUNNER_TEMP/gradle.log"
    ;;
  bazel)
    disk=
    flags=()
    targets=(//benchmark:benchmark)
    if [[ $cache == both ]]; then
      # Only opt keeps aapt from marking the app debuggable.
      flags+=(-c opt)
      # DEX, resources and Kotlin keep separate JVMs alive on the same runner.
      flags+=(--worker_max_instances=1 --worker_max_instances=KotlinCompile=2 --worker_max_multiplex_instances=2)
      if [[ ${PROFILE_MODE:-} == profile-apks ]]; then
        # Keep short actions separate so their costs can be grouped by tool.
        flags+=(--noslim_profile --experimental_record_metrics_for_all_mnemonics --worker_verbose)
      fi
      targets+=(//bazel/android/app:profile_app)
      if [[ -r /proc/meminfo ]]; then
        # Let Bazel reclaim idle JVMs before the final DEX merge and packaging.
        flags+=("--experimental_total_worker_memory_limit_mb=${WORKER_MEMORY_MB:-6144}")
        # A runner shutdown can prevent the final build report from uploading.
        while true; do
          awk '/^MemAvailable:/ {printf "Available memory %.0f MiB\n", $2 / 1024}' /proc/meminfo
          df -Pm "$RUNNER_TEMP" | awk 'NR == 2 {print "Available disk", $4, "MiB"}'
          sleep 30 >/dev/null 2>&1
        done &
        monitor=$!
        trap 'kill "$monitor" 2>/dev/null || true' EXIT
      fi
    fi
    if [[ $cache != cold && $cache != both ]]; then disk="$RUNNER_TEMP/benchmark-bazel"; fi
    bazel build --config=ci --config=android "${flags[@]}" --disk_cache="$disk" \
      --build_event_json_file="$RUNNER_TEMP/bazel.json" \
      --profile="$RUNNER_TEMP/benchmark.json.gz" --experimental_profile_include_target_label \
      "${targets[@]}" 2>&1 | tee "$RUNNER_TEMP/bazel.log"
    ;;
  *) echo "Unknown build tool $tool" >&2; exit 1 ;;
esac
