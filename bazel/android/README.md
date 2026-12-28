# Weekly profile trials

Check out the PR branch and push the commit you want to measure. GitHub resolves
the remote branch once for both runners. Only Gradle publishes weekly profiles.

## Compare both APKs

```sh
gh workflow run baseline-profile.yml --ref "$(git branch --show-current)" -f mode=profile-apks
gh workflow run baseline-profile.yml --ref "$(git branch --show-current)" -f mode=profile-device
```

Run the first command to measure the app and benchmark on fresh runners and
repeat each build without changes. The summary separates the first build from
the repeat. The APK comparison uses a 9,216 MB threshold for releasing idle
Bazel workers. Add `-f worker_memory_mb=6144` to test the lower threshold.

Run the second command for the managed Pixel 6 journeys. Gradle also prepares
installation metadata for the Bazel APKs. Count that time in the whole job
and keep it separate when comparing builds. See the [app guide](app/README.md)
for the local build and generated source checks.

## Compare the benchmark builds

```sh
gh workflow run baseline-profile.yml --ref "$(git branch --show-current)" -f mode=benchmark-apk
```

The Gradle and Bazel jobs start on separate Ubuntu runners without restored
build caches. They build only the x86_64 test APK. The comparison job checks
runner and build inputs and uses the same pairing rules as the Bazel page.
A positive difference means Bazel saved time. Rerun all jobs to obtain a new
pair. A retry of one job cannot pair with the other job from an earlier attempt.

The summary shows step times. Download the JSON to inspect task outcomes,
executed actions, disk cache hits, critical path and APK size.

```sh
gh run download RUN_ID --name benchmark-comparison-1 --dir build/profile-trial
node scripts/metrics/benchmark-summary.mjs build/profile-trial/baseline-profiles.json
```

Replace `RUN_ID` and the attempt number. The artifact contains measurements,
without APKs, Gradle logs, Bazel build events or app keys. Only benchmark
comparisons on main save measurements to the metrics branch.

Use `benchmark-apk-cached` to seed the cache with an extra Kotlin source and
measure reuse on fresh runners. To test reuse across commits, first run
`benchmark-apk-store`. After the branch changes, run `benchmark-apk-reuse`
with `-f cache_run=RUN_ID` from that successful run on the same branch.

## Check the journeys

```sh
gh workflow run baseline-profile.yml --ref "$(git branch --show-current)" -f mode=mixed
```

This longer trial needs the repository's app properties. Each runner builds the
same Gradle app variant and prepares the Gradle test metadata. One runner uses
the Gradle benchmark. The other substitutes the signed Bazel APK, skips Gradle
packaging for that APK and checks its bytes after the tests. Gradle runs the
Pixel 6 API 34 managed device, collects both journeys and merges the profiles
on both runners. These checks do not contribute to Bazel build timings.

Review each job summary for rule changes relative to the checked-in profiles,
including Ktor and OkHttp coverage. A missing test, stale or empty output, or a
drop of more than 10% in baseline rules fails the check. Network responses and
device state can change coverage between runs.

The default `generate` mode runs the Gradle check on a branch. Only the Sunday
schedule and `generate` on main may publish profiles or open a pull request.
