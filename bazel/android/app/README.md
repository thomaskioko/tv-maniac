# Android baseline profile trial

`//bazel/android/app:dependencies` compiles the libraries currently supported from
`:app`'s `nonMinifiedRelease` runtime graph. The trial requires every direct
project dependency before it generates `//bazel/android/app:profile_app`.
Gradle still owns the scheduled job, emulator, profile merge and publication.

The pinned `rules_kmp` fork compiles each library with `kmp_library`. Its Android
source set refines the common sources, even for modules with no Android files.
The benchmark uses `kmp_jvm_library` to compile its instrumentation code.
Both dependency locks must match the toolchain's Kotlin standard library.

## Build and check

With the Android SDK configured for the Android toolchain, run these commands
from the repository root.

```sh
bazel build --config=ci --config=android -c opt --disk_cache= //bazel/android/app:profile_app //benchmark:benchmark
bazel build --config=android //bazel/android/app:dependencies
```

The checked-in targets and Maven lock allow Bazel to build without Gradle.
To refresh after dependency, source-set or compiler changes, export the
application and benchmark variants and check the generated files. Use the
generators from the same release that Bazel verified for this workspace.

```sh
RULES=$(python3 -B bazel/tools/app_rules.py)
./gradlew -I "$RULES/bazel/tools/export_android_app_model.init.gradle" \
  -I "$RULES/bazel/tools/export_android_benchmark_model.init.gradle" \
  :app:bazelAndroidAppModel :benchmark:bazelBenchmarkModel \
  -Papp.debugOnly=false -Dorg.gradle.isolated-projects=false --no-configuration-cache --console=plain
python3 -B "$RULES/bazel/tools/generate_android_benchmark.py" --check
python3 -B "$RULES/bazel/tools/generate_android_app.py" --check --report
```

Run each generator without `--check` and `--report` to write the changes. Review the
generated BUILD file and app-specific lock together. The exporter
resolves external artifacts and reads project metadata. It never assembles an
APK or reads BuildConfig secret values.

## App integration in CI

Every pull request builds the Android debug APK with Gradle. Two Linux
jobs start alongside it.

- `bazel-build-files-check` resolves Bazel modules and checks the generated
  Kotlin and Swift BUILD files.
- `bazel-android-check` runs `bash scripts/ci/check-android-profile.sh`.
  It exports the Android app and benchmark models, checks generated targets
  and locks, builds the Android libraries and the app APK, and compares KSP and
  resource outputs with Gradle. The next step checks the signature, SDK, ABI,
  launcher and profiling access of the APK. The script stops the Gradle and Bazel servers between stages
  and lets Bazel reclaim idle workers above 6,144 MB.

On `main`, CI also passes `--benchmark` to build the benchmark APK in
the same Bazel invocation and checks its ABI and permissions with aapt2.
Gradle builds the release APK and bundle for the size and R8 reports.

CI restores the latest Linux Android disk cache from main. Bazel checks
each action against its inputs and materializes the intermediate files
that Gradle compares. A cache miss runs the same checks from scratch.

Only the current main commit can save outputs. CI skips the upload on
an exact hit. CI always checks generated files and inspects the benchmark
APK on main. Before saving, it drops unused entries and skips the
upload if the cache exceeds 3 GiB. A separate job on main removes older
Android caches after the new one is available. Pull requests need no
cache deletion permissions.

## Manual comparisons

Run Weekly Baseline Profile Generation on the trial branch. Choose
`profile-apks` for a cold build and a second build with the same checkout and
no source changes. The repeat measures local incremental work. It uses the
same runner and counts separately from cross-commit cache reuse.

Choose `profile-device` for the two journeys on a Pixel 6 API 34. Each tool
builds both APKs. A separate Gradle step supplies the installation metadata
for the managed device. The Bazel job replaces both packages, excludes both
Gradle packaging tasks and checks the packages again after the run.
The job totals include that extra metadata step. Only the build step is
suitable for comparing the two build systems.

Use `-c opt` so the app is non-debuggable. The APK contains the local app
configuration. Keep these builds off shared caches. Never upload the APKs,
local properties or compiler output. The trial uploads measurements only.

## Generating libraries

The generator follows the project's dependencies and only includes a library
once all its project dependencies are available. It reuses the existing KMP
common source filegroups and SQLDelight source archive. The generator also writes
`src/androidMain/BUILD.bazel` for Kotlin sources and manifests. It leaves
manual packages alone and excludes unsupported inputs such as Java,
assets and unhandled resources. Keep the iOS source sets unchanged.

Run `python3 -B "$RULES/bazel/tools/generate_android_app.py" --report` to list coverage
and the first unsupported modules. The report omits consumers until their
dependencies build. The benchmark builds `:core:test-tags` separately.

## Check generated Kotlin

The exporter reads common and platform KSP configurations separately.
The generator uses the existing processor lock and the fork's `kmp_ksp`.
Navigation reads JVM dependencies. Feature flags use the published common
annotations for the metadata pass, then run the JVM pass with those outputs.

After building the dependencies, run `python3 -B "$RULES/bazel/tools/check_android_codegen.py" --generate`.
Gradle produces a separate reference. The comparison ignores only blank lines
and Objective-C visibility annotations and imports in navigation sources.
A missing or changed file fails the check.

## Android resources

The same moko generator serves Android and iOS. The Android action uses the
Gradle namespace for the R class and the resources package for MR. It declares
the common and Android Kotlin archives and each locale's strings and plurals.
The fork passes the XML files to the Android resource tools. New resource
kinds fail generation until their inputs and outputs are supported.

The comparison checks Android XML and generated Kotlin against Gradle.
Gradle's empty color containers contain no resource declarations.

## Application inputs

Android-only modules use the release Kotlin source roots, compiler options
and KSP processors. The application uses the non-minified release variant.
The profile manifest expands relative classes in the Android namespace
before the manifest merger applies the application ID. The app supplies the
launcher drawable and the design system supplies the default label, matching
Gradle's resource precedence. The static resource linker needs the adaptive
icons under an API 26 qualifier.

The existing BuildConfig repository provides application settings. The
generated app BuildConfig contains only the release debug flag.

The [shared rules release](https://github.com/thomaskioko/app-bazel-rules/releases/tag/v0.0.3)
provides the Kotlin and Android patches and tests them in a separate workspace.
Update all three archive overrides in the root `MODULE.bazel` together. The
Kotlin patch declares the Compose stability file and lets the app read complete
jars for Metro bindings. The Android patch reuses workers for resources and
AAR extraction. The app owns the module and resource settings in `bazel/app.json`.
