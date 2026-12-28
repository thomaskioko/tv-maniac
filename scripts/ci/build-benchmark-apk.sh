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
  cold|restored|store|previous) ;;
  *) echo "Unknown cache mode $cache" >&2; exit 1 ;;
esac

case "$tool" in
  gradle)
    flag=--build-cache
    if [[ $cache == cold ]]; then flag=--no-build-cache; fi
    ./gradlew --console=plain --profile "$flag" -Papp.debugOnly=false \
      -Pandroid.injected.build.abi=x86_64 :benchmark:assembleNonMinifiedRelease | tee "$RUNNER_TEMP/gradle.log"
    ;;
  bazel)
    disk=
    if [[ $cache != cold ]]; then disk="$RUNNER_TEMP/benchmark-bazel"; fi
    bazel build --config=ci --config=android --disk_cache="$disk" \
      --build_event_json_file="$RUNNER_TEMP/bazel.json" \
      --profile="$RUNNER_TEMP/benchmark.json.gz" --experimental_profile_include_target_label \
      //benchmark:benchmark 2>&1 | tee "$RUNNER_TEMP/bazel.log"
    ;;
  *) echo "Unknown build tool $tool" >&2; exit 1 ;;
esac
