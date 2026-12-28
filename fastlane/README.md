fastlane documentation
----

# Installation

Make sure you have the latest version of the Xcode command line tools installed:

```sh
xcode-select --install
```

For _fastlane_ installation instructions, see [Installing _fastlane_](https://docs.fastlane.tools/#installing-fastlane)

# Available Actions

## iOS

### ios snapshot_tests

```sh
[bundle exec] fastlane ios snapshot_tests
```

Run Snapshot Tests

### ios ui_tests

```sh
[bundle exec] fastlane ios ui_tests
```

Run UI Tests

### ios record_snapshots

```sh
[bundle exec] fastlane ios record_snapshots
```

Re-record snapshot baselines

### ios build_tvmaniac

```sh
[bundle exec] fastlane ios build_tvmaniac
```

Build iOS App and its UI test bundle (Debug, simulator)

### ios certs

```sh
[bundle exec] fastlane ios certs
```

Download signing certificates

### ios build_ipa

```sh
[bundle exec] fastlane ios build_ipa
```

Build signed release IPA

### ios upload_testflight

```sh
[bundle exec] fastlane ios upload_testflight
```

Upload built IPA to TestFlight

### ios latest_build_number

```sh
[bundle exec] fastlane ios latest_build_number
```

Write the highest TestFlight build number of the version in version.txt to a file

### ios distribute_testflight

```sh
[bundle exec] fastlane ios distribute_testflight
```

Add an uploaded build to the TestFlight groups after App Store Connect processes it

### ios build_beta

```sh
[bundle exec] fastlane ios build_beta
```

Build beta and upload to TestFlight

### ios upload_symbols

```sh
[bundle exec] fastlane ios upload_symbols
```

Upload the signed build's dSYMs to Crashlytics and Sentry

### ios deploy_app_store

```sh
[bundle exec] fastlane ios deploy_app_store
```

Attach an uploaded build to its App Store version and submit it for review

### ios build_tvmaniac_ipa

```sh
[bundle exec] fastlane ios build_tvmaniac_ipa
```

Build TvManiac IPA (Debug, simulator)

### ios lint

```sh
[bundle exec] fastlane ios lint
```

Run pinned SwiftLint via Mint against the iOS source tree

### ios format_swift_code

```sh
[bundle exec] fastlane ios format_swift_code
```

Format Swift code with SwiftFormat

### ios check_swift_format

```sh
[bundle exec] fastlane ios check_swift_format
```

Check Swift code formatting with SwiftFormat

----


## Android

### android latest_build_number

```sh
[bundle exec] fastlane android latest_build_number
```

Write the highest version code of the Play Store tracks to a file

### android upload_sentry_mapping

```sh
[bundle exec] fastlane android upload_sentry_mapping
```

Upload the release R8 mapping to Sentry

### android deploy_play_store

```sh
[bundle exec] fastlane android deploy_play_store
```

Deploy AAB to a Play Store track (default: internal)

### android deploy_production

```sh
[bundle exec] fastlane android deploy_production
```

Deploy AAB to Play Store production track

### android distribute_firebase

```sh
[bundle exec] fastlane android distribute_firebase
```

Distribute release APK via Firebase App Distribution

### android promote

```sh
[bundle exec] fastlane android promote
```

Promote a release between tracks

----

This README.md is auto-generated and will be re-generated every time [_fastlane_](https://fastlane.tools) is run.

More information about _fastlane_ can be found on [fastlane.tools](https://fastlane.tools).

The documentation of _fastlane_ can be found on [docs.fastlane.tools](https://docs.fastlane.tools).
