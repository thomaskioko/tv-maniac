# iOS Testing

## Table of Contents

- [Test Layers](#test-layers)
- [Kotlin/Native Tests](#kotlinnative-tests)
- [State Isolation](#state-isolation)
- [Snapshot Tests](#snapshot-tests)
  - [Recording Images](#recording-images)
- [UI Tests](#ui-tests)
- [Launch Environment](#launch-environment)
- [Running Tests](#running-tests)

Android's harness is described in [`integration-testing.md`](integration-testing.md).

## Test Layers

| Layer | Runs | Covers | CI job |
|---|---|---|---|
| Kotlin/Native tests | Simulator, no app | iOS `actual` declarations, [Metro](glossary.md#metro) graph construction, presenter logic on Kotlin/Native | None: run `./gradlew iosTest -Papp.enableIos=true` locally |
| Snapshot tests | Simulator, no app | Rendering of stateless `XScreen` structs | `ios-snapshot-test` each night on `main`. `bazel-ios-snapshot-test` on `main` and on pull requests that change non-Markdown files under `ios/` or [the simulator, bundle wait or test scripts](../../scripts/ci/snapshot-changes.sh) |
| UI tests | Simulator, real app | App launch, graph construction at runtime, framework linking, navigation | `ios-ui-test` and `bazel-ios-ui-test` in `nightly.yml`, every night. A failed run opens an issue |

`fastlane build_tvmaniac` compiles and links the app without launching it. The UI tests are the only layer that starts the binary, so they are the only layer that fails when `AppDelegate.init` throws.

## Kotlin/Native Tests

`./gradlew iosTest` runs every `iosTest` source set on `iosSimulatorArm64`. `HomePresenterIosTest` and `DefaultRootPresenterIosTest` build presenters from a real Metro graph; the rest are unit tests.

That graph is `TestGraph` (`core/integration/infra/src/iosMain/.../TestGraph.kt`), entered through `runTestWithGraph`. `core/integration/infra/src/jvmMain/.../TestGraph.kt` declares the same graph for the JVM. Metro materializes `@DependencyGraph.Factory` per target, so the two cannot share a declaration.

Pass `--continue`. Gradle otherwise stops at the first failing module and reports no others.

## State Isolation

`iosTest` runs one Kotlin/Native binary per module, so every test in a module shares one process and one set of files on disk. `FakeIosPlatformBindingContainer` replaces the three bindings that carry values from one test into the next, matching `TestJvmPlatformBindingContainer` on the JVM:

- **Keychain**: replaces `IosAuthStore` with `FakeAuthStore`. A Kotlin/Native test binary is not an app bundle and holds no keychain entitlement, so `KeychainSettings` fails every read with `-25291`.
- **Preferences**: replaces `DataStorePlatformBindingContainer`, which writes one file in `NSDocumentDirectory`. `createDataStore` in `DataStoreHelper.kt` also caches a single instance for the process, so building a new Metro graph returns the same `DataStore`. The override calls `PreferenceDataStoreFactory.createWithPath` against a unique temporary directory.
- **Database**: replaces `DatabasePlatformBindingContainer`, which opens a named file, with `createNativeSqliteDriver(inMemory = true)`.

A missing override surfaces as an assertion reading a value an earlier test wrote, such as `fontSizePercent=120` in a theme assertion. The failure depends on execution order. Add an override here for every new binding that writes to disk.

## Snapshot Tests

The `Snapshots` scheme runs them, and `ios/Packages/SnapshotTestingLib` holds the harness. Each feature package owns a `Tests/` target that renders its `XScreen` struct in light and dark against committed PNG baselines.

`XView` owns the presenter, and `XScreen` takes a `State` struct and closures. Some `XScreen` files import `TvManiac` for Kotlin types, such as `StatisticsScreen`, `DebugScreen`, `ProfileScreen` and `SettingsScreen`. The snapshot tests build the screens from literal strings and call no presenter.

### Recording Images

Either build system writes the images again, replacing the committed PNGs.

- **Fastlane**: `bundle exec fastlane ios record_snapshots` builds with the `SNAPSHOT_RECORD` compilation condition, so it compiles every Swift target again.
- **Bazel**: `SNAPSHOT_TESTING_RECORD=all SNAPSHOT_SOURCE_ROOT=$PWD bazel test --config=record //ios/Packages:snapshot_tests` records every target, one at a time. Name one target to record one package, such as `//ios/Packages/Settings:SettingsTests`. `swift-snapshot-testing` reads `SNAPSHOT_TESTING_RECORD` when the test runs, so the run compiles no Swift target again. `SNAPSHOT_SOURCE_ROOT` makes the run write into the source folder instead of the runfiles.

`bazel-ios-snapshot-test` runs with `SNAPSHOT_TESTING_RECORD=never`, so a missing or different image fails the job.

`SnapshotTestingLibTests` (`//ios/Packages/SnapshotTestingLib:SnapshotTestingLibTests`) tests the harness: where the images are read from, and when a run counts as a record run.

After a record run, check on disk that each image exists. A test that crashes does not show in a piped log.

## UI Tests

`ios/tvmaniacUITests` drives the app through XCUITest.

`XCUIApplication.launchTvManiac(scenario:environment:arguments:url:)` starts the app with the [launch environment](#launch-environment) below, plus any variables a test passes in `environment`. The iOS Trakt, TMDB and Simkl platform binding containers call `StubHttpEngine.createOrNull()` (`core/integration/stubs`, iosMain), which reads `TVMANIAC_STUB_SCENARIO` and returns a `MockEngine` backed by `MockEngineHandler`. Without the variable it returns null, and each container uses `Darwin.create()`, so the app reaches the live services.

`launchTvManiac` clears the stored state, so onboarding shows. The helper taps Skip and fails when onboarding does not show. To launch the app again with its stored state, remove `TVMANIAC_CLEAR_STATE` and call `app.launch()`.

Under `TVMANIAC_CLEAR_STATE=1`, three Kotlin stores delete their file when Metro first creates them, before anything opens the file:

- `DatabasePlatformBindingContainer` deletes the SQLDelight database.
- `DataStorePlatformBindingContainer` deletes the app preferences file.
- `IosFeatureFlagsBindingContainer` deletes the feature flag overrides that the debug menu saves.

`iOSApp.init` also calls `SettingsAppStorage.clearStoredValuesIfRequested()`, which removes the settings keys that SwiftUI keeps in `UserDefaults`.

The keychain keeps saved credentials. Under `TVMANIAC_STUB_SCENARIO=authenticatedTrakt`, `IosAuthStore` returns stub credentials for Trakt instead of reading them from the keychain. Other providers, such as Simkl, still read the keychain.

`AppLaunchTests` and `SettingsNavigationTests` assert that a screen container exists, which holds in every data state. `DiscoverContentTests` asserts on a show title that only the saved responses contain, and fails when the app reaches the live services instead.

`XCUIApplication.launchShowDetails()` starts the app on show details through the link `tvmaniac://show/1396`. Use it when a test checks show details or a screen that opens from it. Go through Search only when the test checks the route itself, such as the way back.

Wait for an element with `waitToAppear(timeout:)`, `waitToDisappear(timeout:)` or `waitUntilHittable(timeout:)`. They check at once and then after 0.2 seconds, and each pause is longer than the last, up to 1 second. `waitForExistence(timeout:)` and `waitForNonExistence(timeout:)` from XCTest wait about a second before the first check, also when the element is already there. Use the XCTest functions in two cases:

- The test checks that an element does not appear, or does not go away.
- The app has not started the work yet, so an immediate check passes too soon. `ProgressTests` waits this way for the first sync to end.

Locate tabs by index through `app.tabBar.buttons.element(boundBy:)`. SwiftUI discards accessibility identifiers set inside `.tabItem`, so `HomeTestTags` constants do not resolve there.

The UI tests `import TvManiacTestTags` and use its constants, so they read the same tag strings as the app. The `tv-maniac` scheme pre-action runs `embedAndSignAppleFrameworkForXcode` for `:ios-framework` and `:core:test-tags`, which links `TvManiac.framework` and `TvManiacTestTags.framework` into `$BUILT_PRODUCTS_DIR`. Xcode puts that folder on the framework search path. The app and each package target that does `import TvManiac` link `TvManiac`, and `tvmaniacUITests` links `TvManiacTestTags`.

## Launch Environment

| Variable | Effect |
|---|---|
| `TVMANIAC_STUB_SCENARIO` | Names an entry in the Kotlin `Scenarios` table. The app answers HTTP from that scenario's saved responses. |
| `TVMANIAC_FLAG_OVERRIDES` | A JSON object of feature flag key to Boolean, such as `{"enable_account_switch":true}`. Only debug builds read it. The app stores each known key as a debug override, which stays until the app data is cleared or a reset on the debug screen removes it, and logs a `Launch arguments:` line for the keys it applies or ignores. |
| `TVMANIAC_FIXTURE_DIR` | Absolute path to the saved responses. `XCUIApplicationExtensions.swift` derives it from `#filePath`, so it resolves on a laptop and on CI without a build setting. |
| `TVMANIAC_CLEAR_STATE` | Set to `1` to delete the database, the preferences, the feature flag overrides and the SwiftUI settings at launch, as [UI Tests](#ui-tests) describes. The keychain keeps saved credentials. |
| `TVMANIAC_CAROUSEL_AUTOSCROLL` | Set to turn the featured carousel's autoscroll back on. Under `TVMANIAC_STUB_SCENARIO` the carousel holds still, so that tests can assert which show is on screen. |
| `TVMANIAC_DISABLE_ANIMATIONS` | Set to `1` to turn off UIKit animations and the SwiftUI animations of the root view. `launchTvManiac` sets it. The tests of the featured carousel and the test that replaces the cast list with the person sheet set it to `0`, because they check movement. |
| `TVMANIAC_WHATS_NEW` | Takes the place of the What's New highlights of the build, one `Title \| Sentence` for each line. Without it the app shows the highlights that it was compiled with, and a build that was compiled without highlights shows none. |
| `TVMANIAC_CHANGE_LOG` | Takes the place of the change log of the build, in the format of `change-log.txt`: a `# version \| date` line, then one `Label \| Title \| Sentence` line for each change. Without it the app shows the change log that it was compiled with, and a build that was compiled without one shows none. |

XCUITest runs in a separate process from the app, so the launch environment is the only channel between them.

## Running Tests

```bash
# Kotlin/Native
./gradlew iosTest -Papp.enableIos=true -Papp.debugOnly=false --continue

# Snapshots
bundle exec fastlane ios snapshot_tests

# Snapshots with Bazel, one target at a time on the shared simulator
bazel test --config=ci --local_test_jobs=1 //ios/Packages:snapshot_tests

# UI tests
bundle exec fastlane ios ui_tests

# UI tests with Bazel
bazel test --config=ci //ios:tvmaniacUITests
```

The `tv-maniac` and `Snapshots` schemes prepare the Kotlin frameworks through `scripts/build-kmp-framework.sh` inside `xcodebuild`. When `build_tvmaniac snapshots:true` builds both schemes together, the app prepares both frameworks first. Snapshots can then reuse them for the same Debug arm64 simulator SDK. If either framework points elsewhere or lacks a binary, header, module map or property list, the script runs Gradle again. Standalone builds always run Gradle.

Nightly keeps `ios-test-framework-profile` for seven days. Compare its Gradle task times with the pre-action times in `xcode-build-times`. A second Gradle profile indicates that Snapshots needed to prepare the frameworks again.

Every pull request builds the debug simulator app and test bundles in `bazel-build-ios`. Only the snapshot run depends on `snapshot-changes`. The Fastlane jobs run each night on `main` in `nightly.yml`. They build once, in `build-ios`, which runs `build_tvmaniac snapshots:true` to build the `tv-maniac` and `Snapshots` schemes for testing into the same `derived_data`. It builds with fake keys and no `GoogleService-Info.plist`, and uploads `derived_data/Build/Products` as the `ios-build-products` artifact. `ios-snapshot-test` downloads that artifact and runs `fastlane ios snapshot_tests prebuilt:true`, which skips the framework and the app build. `bazel-ios-snapshot-test` builds nothing: it starts its simulator while `bazel-build-ios` builds, then downloads the snapshot test bundle from that job, and runs it on the test simulator with `scripts/ci/run-bazel-snapshot-tests.sh`.

The `ios-ui-test` job in `nightly.yml` runs `fastlane ios ui_tests prebuilt:true` with fake keys. Fastlane uses the `tv-maniac` simulator `.xctestrun` from `build-ios` and skips package resolution. It stops if the archive contains no matching manifest or more than one.

`bazel-ios-ui-test` builds the app and UI test bundle without keys. It runs `//ios:tvmaniacUITests` once with `--flaky_test_attempts=1`. Both jobs run the full suite on one simulator each. Xcode retries each failed test once. A second failure fails the job.

The launch helper checks for the notification sheet only when the Trakt fixture starts signed in. The test that tracks a show checks for the sheet after tapping Track.

Each job summary lists the number of tests, retries, recoveries, failures and total test time across all attempts. It names tests that recovered or still failed. Both jobs keep the result bundle and simulator log when a test fails, even if it passes on retry. When a scheduled run fails, `Post Report` opens an issue. The next passing run closes it.

### Swift / Kotlin dependency boundary

`CoreKit` contains Swift-native infrastructure (including Sentry event handling).
Kotlin protocol adapters live in `TvManiacKit/Interop`; only those adapters convert
Kotlin values or implement Kotlin protocols. The Sentry tests remain in CoreKit.
Each feature package keeps its screens in a Swift-only target whose name ends in `UI`, and its
presenter views in the package target, which converts the Kotlin values and passes the test tags.
`Progress` needs no Kotlin, so it has one target. Snapshot tests depend on the `UI` target. Test
bundle names and snapshot folders are unchanged. A test that needs Kotlin types goes in a target
whose name ends in `MappingTests`, such as `CalendarMappingTests`. The Settings and Statistics
screens read their test tags from an environment value that the presenter view sets.

Two checks keep the boundary:

- SwiftLint reports a Kotlin import in a `UI` target, or in a file that declares a screen or sheet.
- `scripts/ci/check-bazel-swift-boundaries.sh` runs in CI and fails when a `UI` target or a snapshot
  test has a transitive Bazel dependency on `//ios:TvManiac`. It finds the targets by name.
