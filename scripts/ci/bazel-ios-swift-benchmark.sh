#!/usr/bin/env bash
# One independently seeded KSP configuration, with each mutation measured from
# an untouched copy of the seed. Use a dedicated checkout on CI or a local Mac.
set -euo pipefail

script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
mode=${1:?Usage: bazel-ios-swift-benchmark.sh run|mutate|cleanup ...}
cleanup_build() {
    local dir=$1
    if [[ -d "$dir/bazel-benchmark-output" ]]; then
        bazel "--output_base=$dir/bazel-benchmark-output" shutdown
        chmod -R u+w "$dir/bazel-benchmark-output"
        rm -rf "$dir/bazel-benchmark-output"
    fi
}
if [[ "$mode" == cleanup ]]; then
    cleanup_build "${2:?Specify the run directory}"
    exit 0
fi
if [[ "$mode" == mutate ]]; then
    scenario=${2:?Specify scenario}
    case "$scenario" in
        warm) exit 0 ;;
        swift-settings)
            path=ios/Packages/Settings/Sources/Settings/SettingsView.swift
            python3 - "$path" <<'PY'
from pathlib import Path
import sys
p = Path(sys.argv[1])
s = p.read_text()
old = ".id(store.fontSizePercent)"
assert s.count(old) == 1, "Settings benchmark anchor changed"
p.write_text(s.replace(old, ".id(store.fontSizePercent + 1)"))
PY
            ;;
        swift-components)
            path=ios/Packages/Components/Sources/Components/BadgeChip.swift
            python3 - "$path" <<'PY'
from pathlib import Path
import sys
p = Path(sys.argv[1])
s = p.read_text()
old = "Text(text)"
assert old in s, "Components benchmark anchor changed"
p.write_text(s.replace(old, "Text(verbatim: text)", 1))
PY
            ;;
        swift-core)
            path=ios/Packages/CoreKit/Sources/CoreKit/CoreLogger.swift
            printf '\nprivate func benchmarkPrivateProbe() -> Int { 1 }\n' >> "$path"
            ;;
        kotlin-private|kotlin-api)
            path=data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager.kt
            visibility=private
            [[ "$scenario" != kotlin-api ]] || visibility=public
            printf '\n%s fun benchmarkPrivateProbe(): Int = 1\n' "$visibility" >> "$path"
            ;;
        *) echo "Unknown benchmark scenario: $scenario" >&2; exit 1 ;;
    esac
    printf '%s\n' "$path"
    exit 0
fi
[[ "$mode" == run ]] || { echo "Unknown mode: $mode" >&2; exit 1; }
ksp=${2:?Specify full or header}
reps=${3:?Specify 1 or 3 repetitions}
suite=${4:-nightly}
case "$ksp" in full|header) ;; *) exit 1;; esac
case "$reps" in 1|3) ;; *) exit 1;; esac
case "$suite" in
    nightly) scenarios=(warm swift-settings kotlin-private) ;;
    all) scenarios=(warm swift-settings swift-components swift-core kotlin-private kotlin-api) ;;
    *) echo "Unknown suite: $suite" >&2; exit 1 ;;
esac
root=${BAZEL_SWIFT_BENCHMARK_ROOT:?Set BAZEL_SWIFT_BENCHMARK_ROOT to a new scratch directory outside the checkout}
mkdir -p "$root"
root=$(cd "$root" && pwd)
checkout=$(git rev-parse --show-toplevel)
case "$root/" in "$checkout/"*) echo "Benchmark root must be outside the source tree" >&2; exit 1;; esac
[[ -z "$(ls -A "$root")" ]] || { echo "Use an empty benchmark root" >&2; exit 1; }
cd "$checkout"
git diff --quiet && git diff --cached --quiet || { echo "Use a clean checkout" >&2; exit 1; }
export BAZEL_BENCHMARK_BASELINE
BAZEL_BENCHMARK_BASELINE=$(git rev-parse HEAD)
export BAZEL_BENCHMARK_KSP_CLASSPATH="$ksp"
export BENCHMARK_CACHE_KEY="swift-${GITHUB_RUN_ID:-local}-$BAZEL_BENCHMARK_BASELINE-$ksp"
runner="$script_dir/bazel-ios-benchmark.sh"
seed="$root/seed"
restore() {
    if [[ -n "${mutation:-}" ]]; then git restore -- "$mutation"; fi
}
trap restore EXIT
BAZEL_BENCHMARK_ROOT="$seed" bash "$runner" seed true
cleanup_build "$seed"
for scenario in "${scenarios[@]}"; do
    for (( rep=1; rep<=reps; rep++ )); do
        run="$root/$scenario-$rep"
        mkdir -p "$run"
        cp -R "$seed/bazel-benchmark-cache" "$run/bazel-benchmark-cache"
        # Determine the changed file from Git, rather than trusting a mutation's output.
        mutation=$(bash "$script_dir/bazel-ios-swift-benchmark.sh" mutate "$scenario")
        if [[ "$scenario" != warm ]]; then
            [[ "$(git diff --name-only)" == "$mutation" ]] || { echo "Unexpected benchmark mutation" >&2; exit 1; }
        fi
        patch_hash=$(git diff --binary | git hash-object --stdin)
        BAZEL_BENCHMARK_ROOT="$run" bash "$runner" measure true
        printf 'scenario=%s\nrepetition=%s\npatch_hash=%s\n' "$scenario" "$rep" "$patch_hash" >> "$run/bazel-benchmark-events/environment.txt"
        restore
        mutation=
        cleanup_build "$run"
        rm -rf "$run/bazel-benchmark-cache"
    done
done
