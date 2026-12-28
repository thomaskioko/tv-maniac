#!/usr/bin/env bash
set -euo pipefail

case "${1:-}" in
  dev|beta) suffix="-$1" ;;
  release) suffix="" ;;
  *) echo "Expected dev, beta or release" >&2; exit 2 ;;
esac

: "${SIGNING_STORE_PASSWORD:?Missing store password}" "${SIGNING_KEY_PASSWORD:?Missing key password}"

# Keep signing passwords out of the command line.
ORG_GRADLE_PROJECT_releaseStorePassword="$SIGNING_STORE_PASSWORD" \
ORG_GRADLE_PROJECT_releaseKeyPassword="$SIGNING_KEY_PASSWORD" \
bash scripts/ci/gradle.sh :app:bundleRelease :app:assembleRelease \
  -Pandroidx.baselineprofile.skipgeneration=true \
  -Papp.debugOnly=false \
  -Papp.versionSuffix="$suffix" \
  -PreleaseStoreFile=release/app-release.jks \
  -PreleaseKeyAlias=tvmaniac

# Fail before publishing anything if either installer or the R8 mapping is missing.
outputs=app/build/outputs
unzip -tq "$outputs/bundle/release/app-release.aab"
unzip -tq "$outputs/apk/release/app-release.apk"
if [[ ! -s "$outputs/mapping/release/mapping.txt" ]]; then
  echo "::error::Missing release R8 mapping"
  exit 1
fi
