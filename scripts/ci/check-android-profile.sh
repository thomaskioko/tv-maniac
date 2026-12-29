#!/usr/bin/env bash
set -euo pipefail

# Resolve the release once, before stopping Bazel for the Gradle reference build.
tools="$(python3 -B bazel/tools/app_rules.py)/bazel/tools"
./gradlew -I "$tools/export_android_app_model.init.gradle" \
  -I "$tools/export_android_benchmark_model.init.gradle" \
  :app:bazelAndroidAppModel :benchmark:bazelBenchmarkModel \
  -Papp.debugOnly=false -Dorg.gradle.isolated-projects=false --no-configuration-cache --console=plain
python3 -B "$tools/generate_android_benchmark.py" --check
python3 -B "$tools/generate_android_app.py" --check --report

targets=(//bazel/android/app:dependencies //bazel/android/app:profile_app)
if [[ "${1:-}" == --benchmark ]]; then
  targets+=(//benchmark:benchmark)
fi

# Keep the two build systems from holding runner memory at the same time.
./gradlew --stop
# Only opt keeps aapt from marking the app debuggable.
bazel build --config=ci --config=android -c opt --experimental_total_worker_memory_limit_mb=6144 \
  --worker_max_instances=1 --worker_max_instances=KotlinCompile=2 --worker_max_multiplex_instances=2 \
  "${targets[@]}"
bazel shutdown
python3 -B "$tools/check_android_codegen.py" --generate
