#!/usr/bin/env bash
set -euo pipefail

[ "${ACTION:-}" = "clean" ] && exit 0

: "${BUILT_PRODUCTS_DIR:?run this script from an Xcode scheme pre-action}"

cd "$(dirname "$0")/.."

for arch in ${EXCLUDED_ARCHS:-} x86_64; do
  ARCHS="${ARCHS//$arch/}"
done
ARCHS="$(echo "$ARCHS" | xargs)"
export ARCHS

if [ -z "${CONFIGURATION:-}" ]; then
  configuration_dir="$(basename "$TARGET_BUILD_DIR")"
  export CONFIGURATION="${configuration_dir%"$EFFECTIVE_PLATFORM_NAME"}"
fi

if [ -z "${SDK_NAME:-}" ]; then
  sdk_version="$(xcrun --sdk "$SDKROOT" --show-sdk-version)"
  export SDK_NAME="${PLATFORM_NAME}${sdk_version}"
fi

export FRAMEWORKS_FOLDER_PATH="${FRAMEWORKS_FOLDER_PATH:-Frameworks}"

set -- :ios-framework:embedAndSignAppleFrameworkForXcode
# Only the UI test bundle imports the standalone test tags framework.
if [ "${TVMANIAC_DEVICE_ARCHIVE:-}" != YES ] || [ "$CONFIGURATION" != Release ] || [ "${PLATFORM_NAME:-}" != iphoneos ]; then
  set -- "$@" :core:test-tags:embedAndSignAppleFrameworkForXcode
fi
if [ "${TVMANIAC_BUILD_ONLY:-}" = YES ]; then
  set -- "$@" --no-scan --profile
fi

SECONDS=0
./gradlew "$@" -Papp.enableIos=true --console=plain < /dev/null
if [ "${BUILD_TYPE:-}" = dev ] && [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "- Kotlin framework preparation: ${SECONDS}s" >> "$GITHUB_STEP_SUMMARY"
  # Read only the link duration. The full Gradle profile stays on the runner.
  if [ "${TVMANIAC_BUILD_ONLY:-}" = YES ]; then
    profiles=(build/reports/profile/profile-*.html)
    profile="${profiles[${#profiles[@]}-1]}"
    if [ -f "$profile" ]; then
      awk -F '[<>]' '
        />:ios-framework:linkReleaseFrameworkIosArm64</ { link = 1; next }
        link {
          if ($3 ~ /^[0-9.hms ]+$/) print "- Kotlin/Native release link: " $3
          exit
        }
      ' "$profile" >> "$GITHUB_STEP_SUMMARY"
    fi
  fi
fi
