# CI build checks

The weekly jobs run on schedule. Manual dispatch of a weekly release can publish
to testers. For a pull request, use the automated script checks below. They need
no store credentials and never upload an app.

## Reading the run summary

| Job | First checks |
| --- | --- |
| Weekly, beta or tagged iOS archive | Compare setup, package resolution, framework preparation, archive and export. The archive includes the framework, so do not add their durations. |
| Nightly iOS tests | Check that `build-ios` uploaded `ios-build-products` and that the UI and snapshot jobs both unpacked it. |
| Android release | Check the Gradle result and the APK, AAB and R8 mapping checks before inspecting distribution. |
| Gradle checks | Compare elapsed time, tasks restored from the build cache and tasks already up to date. The setup cache policy describes access to the runner cache. |
| Bazel build or test | Compare wall time, critical path, local or worker actions and disk cache reuse. The CI build keeps detailed events and profiles in its artifact. Nightly jobs discard temporary events after reporting. |

## Weekly, beta and release downloads

Open the run in GitHub Actions and select **Artifacts**. Anyone signed in to
GitHub can download them from this public repository. APKs and dSYMs expire
after five days. The changelog stays available for 35 days so the App Store
approval can take up to 30 days.

| Run | Android APK | iOS debug symbols |
| --- | --- | --- |
| Weekly Dev Build Android | `android-dev-apk` | |
| Weekly Dev Build iOS | | `ios-dev-dsyms` |
| Beta Release | `android-beta-apk` | `ios-beta-dsyms` |
| Release Android | `android-release-apk` | |
| Release iOS | | `ios-release-dsyms` |

Only the selected beta platforms build. Each build saves its files before it
uploads the mapping or symbols. A failed symbol upload still stops distribution.

The **Generate Changelog** job uploads `changelog` with the full Markdown,
the plain text for testers and the App Store, and the shorter Google Play notes.
Each section lists the newest changes first. It also holds `whats-new.txt`, with
the `Whats-New` lines of the same commits except `fix` commits, and
`change-log.txt`, with the lines of every release. Each build job downloads the
notes before it builds, and Gradle puts these files in the app as
`BuildConfig.WHATS_NEW` and `BuildConfig.CHANGE_LOG`. A build without the files,
such as a local build, has no highlights and no change log.

- Scheduled builds use the commits since the last successful dev build on that
  branch. If nothing changed, the workflow skips the changelog and build.
- Manual dev builds, first runs and betas use changes since the last public release.
- Tagged builds list the changes since the public release before them. The tag of a
  beta does not count as a release.

If no entry matches `cliff.toml`, the notes identify the commit or release tag.

To preview the changelog without signing or publishing a build, select both
**Skip Android build** and **Skip iOS build** in Beta Release.

## Investigating a timeout

Swift package resolution has two six-minute attempts inside a 14-minute step.
After the first failure, the resolver stops its child processes and discards only
the Xcode package checkout. A second failure stops the build before signing.
The failure artifact includes a log per attempt.

Each attempt starts from the committed pins in `bazel/spm/Package.resolved`. When
Xcode picks another version, the step stops the build and names the packages. Run
`./scripts/ci/update-bazel-pins.sh` and commit the updated pins.

Device archives reuse the resolved packages and skip simulator setup. The package
cache uses the Xcode version and Swift manifests. Only a successful resolution
on a miss or partial match can save a new entry. Every other build only restores
entries. Keep publishing separate from retries and keep signing credentials,
app binaries and compiler outputs from signed builds out of shared caches.

A slow native link needs a different investigation from a stalled download.
See the [local archive comparisons](ios-archive-performance.md) for how to measure
each stage. Include transfer time and compare at least three runs on equivalent
runners. For the nightly test split, compare total runner minutes and elapsed
time separately. UI tests now wait for the common build.

## Local regression checks

Run these from the repository root. The shell tests use temporary fixtures.

```bash
actionlint
ruby scripts/ci/test-build-workflows.rb
ruby scripts/ci/test-release-notes.rb
ruby scripts/ci/test-whats-new.rb
python3 -B scripts/ci/test_weekly_ios.py
bash scripts/ci/test-gradle.sh
bash scripts/ci/test-bazel-ios-benchmark.sh
bash scripts/ci/test-bazel-ios-swift-benchmark.sh
python3 -B -m unittest discover -s scripts/metrics -p 'test_*.py'
```

Keep the benchmark output directory, seed cache and measured commands isolated
from normal builds. See the [Bazel benchmark guide](bazel-ios-benchmark.md).
