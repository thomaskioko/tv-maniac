#!/usr/bin/env bash
set -euo pipefail

# Resolve the release once, before stopping Bazel for the Gradle reference build.
tools="$(python3 -B bazel/tools/app_rules.py)/bazel/tools"
./gradlew -I "$tools/export_android_app_model.init.gradle" \
  -I "$tools/export_android_benchmark_model.init.gradle" \
  :app:bazelAndroidAppModel :benchmark:bazelBenchmarkModel \
  -Papp.debugOnly=false -Dorg.gradle.isolated-projects=false --no-configuration-cache --console=plain
if [[ "${1:-}" == --update-lock ]]; then
  python3 -B "$tools/generate_android_app.py"
  python3 -B "$tools/generate_android_app.py" --check --report
  # Publish only the app lock. Surface any other generated changes for review.
  git diff --exit-code -- . ':(exclude)bazel/android/app/maven_lock.json'
  exit 0
fi

python3 -B "$tools/generate_android_benchmark.py" --check
python3 -B "$tools/generate_android_app.py" --check --report

targets=(//bazel/android/app:dependencies)
if [[ "${1:-}" == --benchmark ]]; then
  targets+=(//benchmark:benchmark)
fi

# Keep the two build systems from holding runner memory at the same time.
./gradlew --stop
bazel build --config=ci --config=android --experimental_total_worker_memory_limit_mb=6144 \
  "${targets[@]}"
bazel shutdown
python3 -B "$tools/check_android_codegen.py" --generate
