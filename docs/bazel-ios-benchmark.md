# Controlled Bazel iOS benchmarks

Use the manually dispatched **Bazel iOS benchmark** workflow after it is available on the default branch. Supply exact 40-character baseline and candidate commit SHAs of this repository. The candidate should contain just one intentional change relative to the baseline (keep the Kotlin version, Xcode version, Bazel version and other build settings fixed).

Start with a warm control (same SHA twice) and one repetition. Then run a leaf Kotlin implementation edit, an isolated SQLDelight query and consumer change, the standalone profile-refresh change, and an exported presenter ABI change. Use three repetitions for decisions and compare median and range of build wall times, critical paths, action counts and accumulated action durations. Header hashes indicate exported ABI changes. The trace can be opened in Perfetto. Raw execution logs may contain command arguments and environment metadata, so do not supply app secrets to the benchmark.

Each dispatch seeds a disk cache for the selected baseline and native-cache setting. The measured jobs run on fresh Mac runners with an exact copy of the seed, a fresh output base and no production disk-cache save or delete. Measured jobs never save the candidate cache. A missing cache fails the measurement rather than silently measuring a cold build. Separate dispatches and native-cache settings cannot share the cache. The baseline and candidate retain their own pinned dependency versions; verify these are equal except when intentionally testing a rule change.

Leave native caches enabled for the Kotlin invalidation work. To compare them later, run independent dispatches with the same baseline/candidate and repetitions and opposite native-cache settings. Compare both leaf and broad changes, not just linking time. These are build benchmarks, not replacements for the regular iOS tests.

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
