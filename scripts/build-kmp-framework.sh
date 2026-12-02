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

./gradlew \
  :ios-framework:embedAndSignAppleFrameworkForXcode \
  :core:test-tags:embedAndSignAppleFrameworkForXcode \
  -Papp.enableIos=true \
  --console=plain < /dev/null
