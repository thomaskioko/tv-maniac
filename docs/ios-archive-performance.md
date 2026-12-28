# Weekly iOS archive measurements

Run **Weekly Dev Build iOS** with `build_only` on a trusted branch to verify signing.
The job reads the current store build number, builds a Release IPA and checks the app
and widget signatures. It skips distribution, symbol uploads and Gradle build scans.
For a stalled Swift package download, check each attempt in the job summary and the
`swift-packages-*.log` files in the failure artifact.

## Kotlin framework preparation

Keep the framework build in the Xcode scheme pre-action. Preparing the link earlier
saved four seconds across three pairs combined and slowed down one run.

| Pair | Sequential (s) | Overlapping (s) | Sequential link (s) | Early link (s) |
| --- | ---: | ---: | ---: | ---: |
| 1 | 142 | 149 | 126.76 | 129.26 |
| 2 | 135 | 127 | 126.23 | 119.66 |
| 3 | 129 | 126 | 120.67 | 119.40 |

For each local pair, warm the Kotlin dependencies, clean only `:ios-framework`, then
time package resolution and `:ios-framework:embedAndSignAppleFrameworkForXcode`.
For the second run, start `:ios-framework:linkReleaseFrameworkIosArm64` with the
resolver, wait for both and then embed. Use the same version, device SDK, Release
configuration, `-Papp.enableIos=true --no-build-cache --no-scan --profile` and dummy
app keys for both. Gradle marked the link up to date in all three subsequent embed
calls. Link times come from the local Gradle profiles.

## Xcode compilation cache

Leave the shared compilation cache off for signed archives. The median was 52.7s
with caching disabled and 49.5s with a restored cache, including local extraction.
Transferring about 504 MB per build could erase the 3.2s benefit.

| Round | Off (s) | Cold (s) | Save (s) | Restore (s) | Warm (s) | Packed (MB) | Tasks reused |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 57.3 | 52.9 | 0.9 | 1.5 | 56.2 | 504.1 | 72% |
| 2 | 52.7 | 52.8 | 0.7 | 1.1 | 48.4 | 503.3 | 72% |
| 3 | 49.4 | 50.9 | 0.6 | 1.1 | 47.7 | 504.2 | 71% |

The local comparison used Xcode 27.2, an already linked Kotlin framework and
resolved Swift packages. Exclude the initial warmup. Repeat these steps three times.

1. Start with a clean source archive, dummy app keys and empty Sentry DSNs. Keep
   signing disabled and set `TVMANIAC_BUILD_ONLY=YES`, `TVMANIAC_DEVICE_ARCHIVE=YES`,
   `BUILD_TYPE=dev` and `COMPILER_INDEX_STORE_ENABLE=NO`. Use a fresh Derived Data
   directory and archive path for each device build.
2. Archive the `tv-maniac` scheme in Release with `COMPILATION_CACHE_ENABLE_CACHING=NO`. Repeat with
   caching and `SWIFT_ENABLE_PREFIX_MAPPING` enabled and an empty
   `COMPILATION_CACHE_CAS_PATH` outside Derived Data.
3. Pack the cache with tar and zstd level 1, move the original aside and unpack it
   back to the same path. Time the third archive with that restored cache. Check
   Xcode's compilation cache metrics for actual reuse.
4. Verify arm64 executables and matching identifiers, versions and build numbers
   for the app and widget. Discard the temporary archives and cache.

Save and restore times cover local compression and extraction. Network transfer,
signing and export are excluded. Keep signed build outputs and caches containing
app keys off shared storage.
