# Benchmark the Bazel iOS build

Compare the Bazel iOS build of two commits when you want to know which actions a change runs again, and how long they take. To check that the app works, use the iOS jobs of the CI workflow instead: a benchmark builds the app and the test bundles, but runs no tests.

A benchmark has two parts:

- The seed builds the baseline commit one time and saves its disk cache.
- A measurement builds the candidate commit from an exact copy of that cache, with a new output base.

A measurement never saves its cache, and a benchmark never changes the caches or the metrics of the normal builds. When the saved cache is missing, the measurement stops.

## Choose the two commits

Make the candidate differ from the baseline by one change. Keep the versions of Kotlin, Xcode, Bazel, and the dependencies the same, unless the version is the change that you measure.

Start with the same commit for both and one repetition. Almost every action then comes from the cache, so the result shows the time that the benchmark itself needs. Then measure the cases that you want to know about:

| Change in the candidate | What it shows |
|---|---|
| The body of one Kotlin function | The smallest Kotlin build |
| One query in a `.sq` file and the code that uses it | The cost of a database change |
| An exported presenter API | How much Swift code compiles again |

Use three repetitions before you make a decision, because the time of one run on a GitHub runner varies.

## Run the benchmark on GitHub

You need the full 40-character SHA of both commits. The workflow must be on `main` before GitHub shows it.

1. On the repository page, select **Actions** > **Bazel iOS benchmark** > **Run workflow**.
2. Enter the baseline and the candidate commit.
3. Select the native cache setting and the number of repetitions, then select **Run workflow**.
4. When the run ends, open its summary to see the metrics. The build profiles are in the artifacts of the run, which GitHub keeps for 30 days.

The benchmark uploads the execution log, which has the arguments and the environment of each command. Don't add secrets to this workflow.

## Run the benchmark on a Mac

You need the Xcode version that CI uses. Run each command from the root of the repository:

1. Copy the benchmark scripts out of the repository, so that they stay the same when you check out another commit:

   ```bash
   tools="$(mktemp -d)"
   scripts/ci/bazel-ios-benchmark.sh prepare "$tools"
   ```

2. Check out the baseline, then build its cache in a new folder:

   ```bash
   seed="$(mktemp -d)"
   BAZEL_BENCHMARK_ROOT="$seed" "$tools/ci/bazel-ios-benchmark.sh" seed true
   ```

   The last argument turns the Kotlin/Native static caches on or off.

3. Check out the candidate.
4. For each repetition, copy the cache to a new folder and measure the build:

   ```bash
   run="$(mktemp -d)"
   cp -R "$seed/bazel-benchmark-cache" "$run/bazel-benchmark-cache"
   BAZEL_BENCHMARK_ROOT="$run" "$tools/ci/bazel-ios-benchmark.sh" measure true
   ```

   The script prints the metrics and saves the results in `$run/bazel-benchmark-events`.

Compare these times only with other runs on the same Mac. To also save the execution log, set `BAZEL_BENCHMARK_EXECUTION_LOG=true`, but only when your environment has no secrets.

## Read the results

Compare the median and the range of the repetitions, not one run. Each measurement has these files:

- `summary/metrics.csv`: the build time, the critical path, and the count and the time of each action type. Actions run in parallel, so the sum of their times is longer than the build.
- `summary/metadata.json`: the hash of each framework header. A different hash means that the exported Kotlin API changed, so Swift code compiles again.
- `profile.gz`: the time of each action. Open it in [Perfetto](https://ui.perfetto.dev).
- `environment.txt`: the commit, the tool versions, and the hardware.

## Compare the KSP classpaths

By default, KSP reads the full libraries of the modules that it depends on, so a change inside a function runs KSP again in each module that depends on it. The `ksp_klib_classpath` option of `rules_kmp` changes what KSP reads:

- `full`: the full libraries. This is the default.
- `header`: only the public API of the libraries. JVM modules and test modules that read internal code keep the full libraries.
- `verify`: runs KSP with both, and fails when the generated code or resources differ.

Before measuring `header`, check that KSP generates the same code.
[App Bazel Rules CI](https://github.com/thomaskioko/app-bazel-rules/actions/workflows/test.yml)
checks both Apple targets on a KSP fixture.

To check the whole app, build it with `verify`. This runs KSP two times, so don't use its build time:

```bash
scripts/ci/bazel-ios-build.sh build "$(mktemp -d)" --@rules_kmp//config:ksp_klib_classpath=verify
```

Then run the benchmark two times with the same two commits: one time with `full` and one time with `header`. Both commits must have a `rules_kmp` version with the option. On GitHub, select the value in the KSP input. On a Mac, set `BAZEL_BENCHMARK_KSP_CLASSPATH=header` for the seed and for each measurement, and use a new seed folder.

Compare the `KotlinKsp` count and time first, then the critical path and the build time.

## Measure a database change

Each module that depends on the SQLDelight module, directly or through another module, compiles again when the generated database API changes. The Genre API, domain and presenter modules don't depend on it: `GenreDao` is in the Genre implementation module, and `ShowEntity` is in `:data:show-model:api`.

CI checks this in `bazel-build-ios`. To check it on a Mac, use the same script:

```bash
scripts/ci/check-bazel-genre-boundary.sh
```

When one of these modules depends on the database again, the script fails and prints the path to it.

To list each app module that depends on the database, use the `report` mode:

```bash
scripts/ci/check-bazel-genre-boundary.sh report
```

The list shows the modules that can compile again. To see which ones do, measure two changes:

- A change inside a query that keeps its parameters and its result, which keeps the generated API.
- A new query or a new column in a result, which changes the generated API.

To compare two module layouts, seed each layout on its own and make the same database change in both. A benchmark from the old layout to the new one measures the move of the modules.

## Compare the build with and without native caches

A local build uses a Kotlin/Native static cache for each library, which `.bazelrc` turns on. CI turns the caches off with `--config=ci`, because most Kotlin changes there reach many modules. Without the caches, Bazel runs fewer actions, but the link of the framework takes longer. This comparison shows which one costs more. Kotlin/Native compiles the code in both cases.

On GitHub, select `both` for the native cache input. The workflow makes one saved cache for each setting, measures the candidate with both, and adds a table to the summary of the run.

The comparison stops when a measurement is missing, or when the commits, the tool versions, or the framework headers differ. It shows a warning when the runners have different hardware.

Keep the KSP classpath the same, and measure each case of [Choose the two commits](#choose-the-two-commits). Change the default for local builds only when the build time is better in all of these cases with three repetitions, and the iOS jobs pass. For CI, weigh each case by how often it occurs in the recorded builds.

### Compare on a Mac

First copy the benchmark scripts, as step 1 of [Run the benchmark on a Mac](#run-the-benchmark-on-a-mac) shows. Close other apps that use the CPU, then compare both settings:

1. Check out the baseline, then build one cache for each setting:

   ```bash
   root="$(mktemp -d)"
   export BAZEL_BENCHMARK_BASELINE="$(git rev-parse HEAD)"
   export BAZEL_BENCHMARK_KSP_CLASSPATH=full
   for mode in true false; do
       BAZEL_BENCHMARK_ROOT="$root/seed-$mode" BENCHMARK_CACHE_KEY="local-$mode" \
           "$tools/ci/bazel-ios-benchmark.sh" seed "$mode"
   done
   ```

2. Check out the candidate.
3. Measure each setting three times and print the table:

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

   The table has the median and the range of each metric for both settings.

## Swift and KSP weekly benchmark

The [Swift and KSP benchmark](../.github/workflows/bazel-ios-swift-benchmark.yml)
runs on Saturday at 02:37 UTC on main. It seeds KSP `full` and `header` independently,
keeps native caches enabled, and measures a warm control, a Settings Swift body
mutation and a private Kotlin API-module implementation mutation. Each measurement
gets a fresh output base and its own copy of the seed disk cache. The job restores
the changed source after every measurement. The manual dispatch supports all six
scenarios (including Components, CoreKit, and exported Kotlin API changes) and
three repetitions. Weekly observations are smoke samples, not speedup claims.

On a dedicated clean macOS checkout:

```bash
BAZEL_SWIFT_BENCHMARK_ROOT="$(mktemp -d)" scripts/ci/bazel-ios-swift-benchmark.sh run full 1 nightly
BAZEL_SWIFT_BENCHMARK_ROOT="$(mktemp -d)" scripts/ci/bazel-ios-swift-benchmark.sh run header 3 all
```

Use separate scratch roots. Keep output and compiler logs free of secrets. The
`summary/actions.csv` file lists locally executed actions by target and primary
output; its critical-path column matches overlapping trace components with the same
action name (unmatched components are not attributed). The usual metrics now include link, bundle and
signing action time, and aggregate framework header bytes. Action time is not
wall-clock time. For a **separate** diagnostic run, use
`scripts/ci/profile-swift-compiler.sh /path/to/output`; the frontend timing flags
change action keys and should never be used in measured runs. Explicit Swift
module features are intentionally not enabled.
