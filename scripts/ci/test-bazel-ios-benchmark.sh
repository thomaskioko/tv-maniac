#!/usr/bin/env bash
# Exercise seed provenance and mode isolation without a Mac or real Bazel.
set -euo pipefail
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
mkdir -p "$temp/tools" "$temp/bin" "$temp/repo"
cp "$script_dir/bazel-ios-benchmark.sh" "$temp/tools/"
cat > "$temp/bin/bazel" <<'EOF'
#!/usr/bin/env bash
for flag in "$@"; do
    if [[ "$flag" == --build_event_json_file=* ]]; then
        echo '{"buildMetrics":{"timingMetrics":{"wallTimeInMs":"7000"}}}' > "${flag#*=}"
        exit 37
    fi
done
echo "bazel 9.0.0"
EOF
cat > "$temp/bin/xcodebuild" <<'EOF'
#!/usr/bin/env bash
printf 'Xcode 27.2\nBuild version 123\n'
EOF
cat > "$temp/bin/sysctl" <<'EOF'
#!/usr/bin/env bash
case "$2" in hw.ncpu) echo 4;; hw.memsize) echo 8589934592;; esac
EOF
cat > "$temp/tools/bazel-ios-build.sh" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
case "$1" in
    build)
        mkdir -p "$BAZEL_OUTPUT_BASE" "$2"
        printf '%s\n' "$@" > "$2/flags"
        for flag in "$@"; do
            if [[ "$flag" == --disk_cache=* ]]; then
                mkdir -p "${flag#*=}/cas"
                touch "${flag#*=}/cas/entry"
            fi
        done
        ;;
    headers) mkdir -p "$2" ;;
    summary) mkdir -p "$2/summary"; echo 'build/wall-time,70' > "$2/summary/metrics.csv" ;;
    *) exit 1;;
esac
EOF
chmod +x "$temp/bin/"*
export PATH="$temp/bin:$PATH"
cd "$temp/repo"
git init -q
git -c user.email=fixture@example.com -c user.name=Fixture commit --allow-empty -qm fixture
baseline=$(git rev-parse HEAD)
export BAZEL_BENCHMARK_BASELINE="$baseline"
export BAZEL_BENCHMARK_KSP_CLASSPATH=full
export BENCHMARK_CACHE_KEY=fixture-true
unset GITHUB_STEP_SUMMARY
result=0
GITHUB_STEP_SUMMARY="$temp/summary" bash "$script_dir/bazel-ios-build.sh" measure test //:fixture || result=$?
test "$result" = 37
grep -q 'Bazel test took 7.0s' "$temp/summary"
runner="$temp/tools/bazel-ios-benchmark.sh"
BAZEL_BENCHMARK_ROOT="$temp/seed" bash "$runner" seed true
manifest="$temp/seed/bazel-benchmark-cache/benchmark-seed.env"
grep -Fxq "baseline=$baseline" "$manifest"
grep -Fxq 'native_caches=true' "$manifest"

mkdir -p "$temp/wrong" "$temp/right" "$temp/wrong-baseline" "$temp/wrong-ksp"
for mode in wrong right wrong-baseline wrong-ksp; do
    cp -R "$temp/seed/bazel-benchmark-cache" "$temp/$mode/bazel-benchmark-cache"
done
if BAZEL_BENCHMARK_ROOT="$temp/wrong" bash "$runner" measure false; then
    echo "A cache seeded with true was accepted for false" >&2
    exit 1
fi
if BAZEL_BENCHMARK_BASELINE=0000000000000000000000000000000000000000 BAZEL_BENCHMARK_ROOT="$temp/wrong-baseline" bash "$runner" measure true; then
    echo "A cache from the wrong baseline was accepted" >&2
    exit 1
fi
if BAZEL_BENCHMARK_KSP_CLASSPATH=header BAZEL_BENCHMARK_ROOT="$temp/wrong-ksp" bash "$runner" measure true; then
    echo "A cache from the wrong KSP classpath was accepted" >&2
    exit 1
fi
BAZEL_BENCHMARK_ROOT="$temp/right" bash "$runner" measure true
grep -Fxq -- '--@rules_kmp//config:native_caches=true' "$temp/right/bazel-benchmark-events/flags"
grep -Fxq "baseline=$baseline" "$temp/right/bazel-benchmark-events/environment.txt"
cmp "$manifest" "$temp/right/bazel-benchmark-events/seed.env"

# The disabled-cache experiment uses an independent seed and passes false to the build.
BENCHMARK_CACHE_KEY=fixture-false BAZEL_BENCHMARK_ROOT="$temp/seed-off" bash "$runner" seed false
mkdir -p "$temp/run-off"
cp -R "$temp/seed-off/bazel-benchmark-cache" "$temp/run-off/bazel-benchmark-cache"
BENCHMARK_CACHE_KEY=fixture-false BAZEL_BENCHMARK_ROOT="$temp/run-off" bash "$runner" measure false
grep -Fxq -- '--@rules_kmp//config:native_caches=false' "$temp/run-off/bazel-benchmark-events/flags"
grep -Fxq 'native_caches=false' "$temp/run-off/bazel-benchmark-events/seed.env"
echo "Benchmark seed provenance checks passed"
