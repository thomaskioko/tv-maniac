# Controlled Bazel iOS benchmarks

Use the manually dispatched **Bazel iOS benchmark** workflow after it is available on the default branch. Supply exact 40-character baseline and candidate commit SHAs of this repository. The candidate should contain just one intentional change relative to the baseline (keep the Kotlin version, Xcode version, Bazel version and other build settings fixed).

Start with a warm control (same SHA twice) and one repetition. Then run a leaf Kotlin implementation edit, an isolated SQLDelight query and consumer change, the standalone profile-refresh change, and an exported presenter ABI change. Use three repetitions for decisions and compare median and range of build wall times, critical paths, action counts and accumulated action durations. Header hashes indicate exported ABI changes. The trace can be opened in Perfetto. Raw execution logs may contain command arguments and environment metadata, so do not supply app secrets to the benchmark.

Each dispatch seeds a disk cache for the selected baseline and each requested native-cache setting. The measured jobs run on fresh Mac runners with an exact copy of the seed, a fresh output base and no production disk-cache save or delete. Measured jobs never save the candidate cache. A missing cache fails the measurement rather than silently measuring a cold build. Separate dispatches and native-cache settings cannot share the cache. The baseline and candidate retain their own pinned dependency versions; verify these are equal except when intentionally testing a rule change.

Leave native caches enabled for the Kotlin invalidation work. Use the paired experiment below to compare on and off with the same baseline/candidate and repetitions. These are build benchmarks, not replacements for the regular iOS tests.

## Run locally on macOS

Use the same Xcode version as CI and run from the repository root. Preserve the benchmark tools from the benchmark branch before changing checkouts:

```bash
tools="$(mktemp -d)"
scripts/ci/bazel-ios-benchmark.sh prepare "$tools"
```

Checkout the baseline, then seed a fresh directory:

```bash
seed="$(mktemp -d)"
BAZEL_BENCHMARK_ROOT="$seed" "$tools/ci/bazel-ios-benchmark.sh" seed true
```

Checkout the candidate. For every repetition, copy the immutable baseline cache to a new directory and run with a new output base:

```bash
run="$(mktemp -d)"
cp -R "$seed/bazel-benchmark-cache" "$run/bazel-benchmark-cache"
BAZEL_BENCHMARK_ROOT="$run" "$tools/ci/bazel-ios-benchmark.sh" measure true
```

Results are in `$run/bazel-benchmark-events`. No production cache or metrics branch is touched. Compact execution logging is off by default locally: set `BAZEL_BENCHMARK_EXECUTION_LOG=true` only in a secret-free environment. Local results are comparable to other runs on that machine, not directly to GitHub-hosted runner timings.

## Evaluate header-only KSP classpaths

Full KLIB inputs remain the default. The updated rules support an opt-in
`header` mode for non-friend native/common dependencies and a `verify` mode
that runs both classpaths and fails if generated source or resource archives
differ. JVM and friend inputs are unchanged.

Verify the native KSP fixtures locally:

```bash
scripts/ci/check-bazel-ksp-headers.sh
```

Before timing, verify the actual app targets too on a Mac (this intentionally
runs KSP twice and is not a benchmark):

```bash
scripts/ci/bazel-ios-build.sh build "$(mktemp -d)" --@rules_kmp//config:ksp_klib_classpath=verify
```

For timings, use two independent benchmark dispatches with the **same** baseline
and candidate, both including the updated rules pin, selecting `full` and
`header` respectively. Keep native caches enabled and use three repetitions.
Locally set `BAZEL_BENCHMARK_KSP_CLASSPATH=header` for both seed and measure, and
use a distinct cache from the full-classpath run. Compare KSP action counts,
critical path, cache hits, Kotlin/Native recompiles and Swift recompiles. Do not
switch the default until the app verification and controlled comparisons pass.

## Isolate SQLDelight changes

The Genre repository, domain module and Genre Shows presenter should not
compile against the generated database API. The concrete Genre DAO stays in
the implementation module; the reusable `ShowEntity` DTO keeps its package
but lives in `:data:show-model:api`. The unused legacy repository observation
that exposed a generated `Tvshow` row was removed. The database schema and
queries are unchanged.

Check the boundary on both Apple architectures (also exercised by CI):

```bash
scripts/ci/check-bazel-genre-boundary.sh
```

For a before/after inventory, preserve the script outside the checkout and run
it from the repository root at both commits:

```bash
scripts/ci/check-bazel-genre-boundary.sh report
```

This reports possible reverse dependencies from Bazel's unconfigured graph,
not actual cache misses. Compare it with trace/execution data.

Do not benchmark the one-time module move as though it were an incremental
SQL change. Seed each layout separately, then apply the same isolated Genre
Shows SQL change to its respective baseline, keeping the native-cache and KSP
settings fixed. Include a signature-preserving query-body edit and a query
projection/API edit; use a warm control and three repetitions per case. Compare
KotlinNativeCompile, KotlinNativeCache and KotlinKsp counts and durations,
critical path and header hashes. Expect fewer affected Genre targets, not
elimination of every database-dependent compile; other feature APIs still
expose database types. Run the existing Genre repository, DAO and presenter
tests and check the generated BUILD files against Gradle before merging.

## Separate Kotlin/Native static cache experiment

Production builds still enable native caches via `.bazelrc`. Disabling
`@rules_kmp//config:native_caches` does not disable Kotlin/Native compilation;
it tests whether fewer per-library cache actions outweigh the cost of whole
framework linking. Keep KSP mode fixed (start with `full`) and do not change
runners or any other build settings.

Select `native_caches: both` in **Bazel iOS benchmark**. Each mode has its own
immutable baseline cache and one or three independent candidate measurements
on fresh GitHub-hosted runners. Each restore checks the seed manifest against
the selected baseline SHA, mode, KSP classpath, Bazel and Xcode versions.
A lightweight summary job compares the medians and observed ranges, action
counts and cumulative action seconds, and checks framework header hashes. It
fails on missing measurements, different versions, or mismatched headers.
It also flags observed runner CPU/memory differences. Traces and execution
logs are retained separately; benchmark caches still share GitHub's storage
quota with other caches.

Run the following cases separately (one repetition for a smoke test, three
per setting for decisions):

| Case | Baseline/candidate | Why |
| --- | --- | --- |
| Warm control | Same SHA | Detect measurement and cache overhead, including full link cost. |
| Leaf Kotlin implementation | One method-body edit, stable ABI | Test the main expected benefit of native caches. |
| Broad Kotlin/SQLDelight change | Same isolated Genre Shows query/consumer edit in each mode | Test the expensive remaining rebuild case. |
| Profile refresh / presenter | Same refresh edit or exported ABI edit in each mode | Test changes with framework and Swift rebuilds. |

Use exact SHAs from the same layout, after the prior optimizations are
validated. Report wall time, critical path, native compile/cache/link action
counts and seconds, KSP and Swift actions, and header hashes. An increase in
link time can offset the elimination of native cache work; only switch the
default in a later change if the measured wall-time trade-off is worthwhile
across representative cases, and the regular iOS builds and tests pass.
Do not interpret a single runner timing as an improvement.

### Paired experiment locally

Prepare the benchmark tools while on this branch (as described above), then
check out the desired baseline and run:

```bash
root="$(mktemp -d)"
export BAZEL_BENCHMARK_BASELINE="$(git rev-parse HEAD)"
export BAZEL_BENCHMARK_KSP_CLASSPATH=full
for mode in true false; do
    BAZEL_BENCHMARK_ROOT="$root/seed-$mode" BENCHMARK_CACHE_KEY="local-$mode" \
        "$tools/ci/bazel-ios-benchmark.sh" seed "$mode"
done
```

Checkout the candidate (or leave the baseline for a warm control). Use a new
output base and copy of the matching immutable seed for every repetition:

```bash
candidate="$(git rev-parse HEAD)"
mkdir -p "$root/results"
for rep in 1 2 3; do
    for mode in true false; do
        run="$root/run-$mode-$rep"
        mkdir -p "$run"
        cp -R "$root/seed-$mode/bazel-benchmark-cache" "$run/bazel-benchmark-cache"
        BAZEL_BENCHMARK_ROOT="$run" BENCHMARK_CACHE_KEY="local-$mode" \
            "$tools/ci/bazel-ios-benchmark.sh" measure "$mode"
        cp -R "$run/bazel-benchmark-events" "$root/results/bazel-benchmark-summary-native-$mode-$rep"
    done
done
python3 "$tools/metrics/compare-bazel-native-caches.py" "$root/results" \
    --baseline "$BAZEL_BENCHMARK_BASELINE" --candidate "$candidate" \
    --ksp-classpath "$BAZEL_BENCHMARK_KSP_CLASSPATH" --repetitions 3
```

Keep the local machine otherwise idle and do not mix local and CI samples.
Compact execution logging remains disabled by default locally.
