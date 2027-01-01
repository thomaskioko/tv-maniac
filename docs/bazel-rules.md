# Use the shared Bazel rules

[App Bazel Rules](https://github.com/thomaskioko/app-bazel-rules) ships the Kotlin and
Swift macros, Gradle export and BUILD file generators together. [rules_kmp](https://github.com/thomaskioko/rules_kmp)
supplies the compiler rules and toolchains. This app pins each dependency separately in
[MODULE.bazel](../MODULE.bazel). The app also owns its Maven and Swift pins, plugin
targets, iOS runner and [generator settings](../bazel/app.json).

## Check and regenerate

Use Bazelisk, Python 3, Java 21 and Swift. From the repository root, run
`./scripts/ci/check-bazel-build-files.sh` to export the model and check the tracked files.
Bazel verifies the release checksum. The scripts in `bazel/tools` ask Bazel where it
unpacked that release, so they also pick up a local override.

After editing Gradle modules or Swift manifests, regenerate and inspect the diff.

```sh
./scripts/ci/export-bazel-gradle-model.sh
python3 bazel/tools/generate_build_files.py
python3 bazel/tools/generate_swift_build_files.py
./scripts/ci/check-bazel-build-files.sh
```

These commands do not write the Android app targets. After a change to the modules or dependencies of
the Android app, also run the [Android app generator](../bazel/android/app/README.md#build-and-check).

If dependency pins changed, use `./scripts/ci/update-bazel-pins.sh` on macOS.
For a Kotlin compiler update, run `scripts/update-bazel-kotlin.sh <version>` and align
the Gradle plugin version. Changes to the shared language level or compiler options
also require a compatible rules release.

## Try a local checkout

Add the following line to the ignored `user.bazelrc` using an absolute path.

```text
common --override_module=app_bazel_rules=/absolute/path/to/app-bazel-rules
```

Run the checks above and the app build. Remove the override before checking a release.

## Upgrade or roll back

1. Copy the `app_bazel_rules` dependency and archive override from the
   [release notes](https://github.com/thomaskioko/app-bazel-rules/releases) into `MODULE.bazel`.
   For rollback, use the previous release.
2. Run `bazel mod deps --lockfile_mode=update` and the generation checks above.
3. Review the module lock and generated files. Include those changes with the pin in one
   pull request. The iOS build and snapshots check the integration. The shared repository
   runs the generator and macro fixture suites.
