# Configuration Setup

For automated checks and release timings, see [CI build checks](ci-builds.md).

## Quick start

One command sets up everything:

```bash
./scripts/setup.sh
```

It is idempotent (safe to re-run) and platform-aware:

- **macOS**: full setup, including the iOS toolchain (Homebrew tools, pinned SwiftLint, fastlane), and resolved SwiftPM packages.
- **Linux / Windows** (Git Bash or WSL): Android setup only. iOS steps are skipped, since iOS builds require a Mac with Xcode.

Run `./scripts/setup.sh --check` to report environment state without changing anything.

After it finishes, fill in your API keys in `local.properties` (see [Credentials](#credentials)), then build:

```bash
./gradlew :app:assembleDebug          # Android
# iOS (macOS): open ios/tv-maniac.xcodeproj in Xcode and run; the scheme builds the Kotlin framework.
```

### What it does

- Creates `local.properties` from `local.properties.template`, filling in `sdk.dir` when it can detect your Android SDK.
- Installs the git hooks via [lefthook](https://lefthook.dev) (see [Git hooks](#git-hooks)).
- Verifies the Gradle JDK toolchain. Gradle auto-provisions Azul JDK 21, so no manual JDK install is needed.
- macOS only: `brew bundle` (Mint, SwiftFormat, lefthook), `mint bootstrap` (pinned SwiftLint), `bundle install` (fastlane), and resolves SwiftPM packages.

Homebrew is the one macOS prerequisite the script offers to install if missing. Everything else it installs for you.

## Credentials

`local.properties` is gitignored. The build reads these keys from it, or from environment variables of the same name. A key left at its `your_...` placeholder builds but fails at runtime (for example, a TMDB 401), so fill in every value except `SENTRY_DSN_ANDROID` and `SENTRY_DSN_IOS`, which can stay blank.

CI reads the keys from one repository secret, `APP_PROPERTIES`, which holds the key lines of `local.properties`. The `setup-gradle` action writes them to `local.properties` and masks each value in the logs. To add a key, add it to `core/appconfig/implementation/build.gradle.kts` and to `local.properties.template`, then update the secret with the key lines of a filled-in `local.properties`:

```bash
keys=$(grep -oE '^[A-Z_]+=' local.properties.template | paste -sd'|' -)
grep -E "^($keys)" local.properties | gh secret set APP_PROPERTIES
```

The command takes the key names from `local.properties.template`, so it needs no change for a new key.

To set the secret by hand instead, open **Settings > Secrets and variables > Actions** in the repository, and add or edit `APP_PROPERTIES`. Its value has one key on each line, with the names of `local.properties.template`:

```properties
TMDB_ACCESS_TOKEN=eyJhbGciOiJIUzI1NiJ9.example
TRAKT_CLIENT_ID=0123456789abcdef
TRAKT_CLIENT_SECRET=fedcba9876543210
TRAKT_REDIRECT_URI=tvmaniac://auth/trakt
SIMKL_CLIENT_ID=0123456789abcdef
SIMKL_CLIENT_SECRET=fedcba9876543210
SIMKL_REDIRECT_URI=tvmaniac://auth/simkl
SENTRY_DSN_ANDROID=
SENTRY_DSN_IOS=
```

- Write each line as `KEY=value`, with no space around `=`.
- Do not put quotes around a value, and do not start a line with `export`.
- Keep a key with no value as `KEY=`. The build needs every key of the template.
- Blank lines and lines that start with `#` are skipped.

`scripts/ci/write-local-properties.sh` stops the job at a line that breaks these rules, and names the line number.

### TMDB
[Create a TMDB app](https://www.themoviedb.org/settings/api), then copy its API Read Access Token (not the API Key) into `TMDB_ACCESS_TOKEN`. The app sends it in the `Authorization: Bearer` header.

### Trakt
[Create a Trakt app](https://trakt.tv/oauth/applications/new).
- Redirect URI: `tvmaniac://auth/trakt`
- Copy the Client ID and Client Secret into `TRAKT_CLIENT_ID` and `TRAKT_CLIENT_SECRET`.

### Simkl
[Create a Simkl app](https://simkl.com/settings/developer/).
- Redirect URI: `tvmaniac://auth/simkl`
- Copy the Client ID and Client Secret into `SIMKL_CLIENT_ID` and `SIMKL_CLIENT_SECRET`.

### Sentry (optional)
Copy the DSN of each Sentry project (Project Settings > Client Keys) into `SENTRY_DSN_ANDROID` and `SENTRY_DSN_IOS`. The build needs both keys, and a blank value runs the app with Sentry off.

The Android release workflows upload the R8 mapping to the `tvmaniac-android` Sentry project with `bundle exec fastlane android upload_sentry_mapping`. Add the repository secrets `SENTRY_AUTH_TOKEN` and `SENTRY_ORG_SLUG` for them. A release job fails when the upload fails.

Weekly, beta and tagged iOS builds save the dSYM ZIP before `bundle exec fastlane ios upload_symbols` sends it to Crashlytics and the `tvmaniac-ios` Sentry project. They use the same two Sentry secrets and fail the job if the upload fails.

## Firebase Crashlytics (optional)

Crash reporting is disabled unless configured. Debug builds never send reports to Crashlytics. Every report from a build that the workflows distribute has a `build_type` key: `dev`, `beta` or `release`.

- **Android**: Place `google-services.json` in `app/`.
- **iOS**: Place `GoogleService-Info.plist` in `ios/ios/Firebase/Debug/` (and `ios/ios/Firebase/Release/` for release builds).

Both files are gitignored. For CI/CD, store them as base64-encoded secrets.

## Git hooks

Hooks are managed by [lefthook](https://lefthook.dev) and installed by `./scripts/setup.sh`, or directly with `./scripts/install-git-hooks.sh`. Hook behavior is defined in `git-hooks.yml`; a tracked `scripts/git-hooks/pre-commit` (activated through `core.hooksPath`) points lefthook at that file and runs it.

On commit, the pre-commit hook runs only against your **staged** files: it auto-formats them (Spotless for Kotlin, SwiftFormat for Swift), re-stages the results, and lints staged Swift with SwiftLint. Formatting is applied for you, so a clean commit does not bounce back.

- Skip the hook for one commit: `git commit --no-verify`.
- Non-macOS contributors: install lefthook (`brew install lefthook` or a [release binary](https://github.com/evilmartians/lefthook/releases)), then run `./scripts/install-git-hooks.sh`.

## Start the debug app in a given state

Use `scripts/run.sh` to start the installed debug app with feature flag overrides, stub data or empty app data. It works with an Android emulator and an iOS simulator, and it prints what the app applied:

```bash
scripts/run.sh --device emulator-5554 --scenario search --flag enable_account_switch=true
```

For an iOS simulator, pass its UDID or `booted` as the device. For a stub scenario on iOS, run the script from inside the checkout, because the stub data comes from there. You need Java 17 or later on your `PATH`.

The script runs the [launcher](https://thomaskioko.github.io/app-gradle-plugins/launcher/) of app-gradle-plugins, which lists all options. The first run downloads the version in `gradle/libs.versions.toml` from Maven Central. With `use.maven.local=true` in `gradle.properties`, the script uses the jar that `publishLocal` put in `~/.m2`.

The next section describes what the launcher sends to the Android app.

## Android launch extras

You can open the Android debug app with feature flag overrides and stub data, without taps in the debug screen. `MainActivity` reads two string extras of the intent that starts it. Release builds read neither.

| Extra | Effect |
|---|---|
| `TVMANIAC_FLAG_OVERRIDES` | A JSON object of feature flag key to Boolean. The app stores each known key as a debug override, which stays until you clear the app data or reset it on the debug screen. |
| `TVMANIAC_STUB_SCENARIO` | With `unauthenticated`, `search`, `unairedSeason` or `upcomingEpisode`, the Trakt and TMDB clients answer from the saved responses of that scenario. `none` returns them to the live services. The app ignores every other name, also `authenticatedTrakt`, which only iOS supports. |

The app stores the scenario until you pass `none` or clear the app data. When the scenario changes, the app restarts itself once.

Data that a stub scenario saved stays in the app database after `none`, so on an install with real data, the test shows mix with yours. Use an install without real data, or clear the app data after the scenario.

The app reads the extras only when it creates `MainActivity`, so pass `-S` to stop a running app first:

```bash
adb shell am start -S -n com.thomaskioko.tvmaniac.debug/com.thomaskioko.tvmaniac.app.MainActivity \
  --es TVMANIAC_FLAG_OVERRIDES "'{\"enable_account_switch\":true}'" \
  --es TVMANIAC_STUB_SCENARIO search
```

Keep both sets of quotes around the JSON. The shell on the device reads the value again, and without the single quotes it removes the double quotes, so the app ignores the overrides.

The app logs what it applied and what it ignored:

```bash
adb logcat -d -s LaunchArguments
```

## The Kotlin framework in Xcode

The `tv-maniac` and `Snapshots` schemes run `scripts/build-kmp-framework.sh` as a pre-action. On a standalone build or the first scheme of a shared build, the script runs the Kotlin Gradle plugin task `embedAndSignAppleFrameworkForXcode` for `:ios-framework` and `:core:test-tags`, which links `TvManiac.framework` and `TvManiacTestTags.framework` into `$BUILT_PRODUCTS_DIR`. The Swift packages `import TvManiac` and find the framework there. The task reads the Xcode build settings, so the framework builds only inside `xcodebuild` or Xcode, and it rebuilds after every Kotlin change.

In [the shared test build](architecture/ios-testing.md), Snapshots reuses both frameworks from the app build for the same Debug arm64 simulator SDK. If either framework is missing, incomplete or points to a different build, the script runs Gradle again.

Build and test iOS code through the `tv-maniac` and `Snapshots` schemes.

### Open one package and its previews

To open one Swift package and render its SwiftUI previews, do the following:

1. Run the script with the path of the package, for example `Search`:

   ```bash
   scripts/open-package.sh ios/Packages/Search
   ```

   The script writes a scheme file with the same pre-action into the package's `.swiftpm` folder, and opens the package with `xed`. Git ignores the scheme file.
2. In Xcode, select **Editor > Canvas > Legacy Preview Execution**. The default preview execution fails with "Failed to launch app in reasonable time", because the Kotlin framework is static.
3. Build the package, or open a preview such as `Loading` in `SearchScreenPreviews.swift`.

The pre-action builds the Kotlin framework. app-gradle-plugins then links it into the folder that previews build against, and copies its string bundle next to the link (see [SwiftUI previews](https://thomaskioko.github.io/app-gradle-plugins/plugins/multiplatform/#swiftui-previews)). The link applies to simulator builds only. A post-action (`scripts/copy-preview-bundles.sh`) copies the string bundle into each preview framework in `PackageFrameworks/`, where moko looks for it. No step is needed before Xcode, also after `./gradlew clean`.

## iOS Toolchain (macOS Only)

`./scripts/setup.sh` installs this for you. To run the steps manually:

```bash
brew bundle install   # Mint + SwiftFormat
mint bootstrap        # pinned SwiftLint
bundle install        # fastlane
```

`mint bootstrap` installs the SwiftLint version pinned in the Mintfile. Local developers and CI run the same version, so lint results are reproducible. The Xcode build's Run Script phase invokes SwiftLint via `mint run swiftlint`; CI invokes the matching version via a pinned `ghcr.io/realm/swiftlint` Docker image.

Custom theming rules are at error severity. Reintroducing `@Theme`, hardcoded `.font(.system(size:))`, or a fixed color such as `.foregroundColor(.white)`, `Color.orange` or `Color(hex:)` fails the build. A new color goes in `design-tokens/tokens.json`.

If Mint is missing locally, the Xcode build prints a warning and skips the lint phase. CI still enforces the rules, so a pull request that introduces a violation fails before merge. Bump the pinned version by editing both `Mintfile` and the Docker tag and digest in `.github/workflows/ci.yml`.
