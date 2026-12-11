#!/usr/bin/env bash
# Builds one Swift package alone, as scripts/open-package.sh opens it in Xcode: the package scheme
# that the script writes builds the Kotlin framework in its pre-action.
# Usage: build-package-alone.sh <path-to-swift-package> [derived-data-path]
set -euo pipefail

package_dir="${1:?Usage: build-package-alone.sh <path-to-swift-package> [derived-data-path]}"
derived_data="${2:-$PWD/build/package-alone}"
scheme="$(basename "$package_dir")"

# open-package.sh ends by opening Xcode with xed, which a CI runner does not need.
stub_dir="$(mktemp -d)"
printf '#!/bin/sh\nexit 0\n' > "$stub_dir/xed"
chmod +x "$stub_dir/xed"
PATH="$stub_dir:$PATH" ./scripts/open-package.sh "$package_dir"

cd "$package_dir"
xcodebuild build \
  -scheme "$scheme" \
  -destination "generic/platform=iOS Simulator" \
  -derivedDataPath "$derived_data" \
  -skipPackagePluginValidation \
  -skipMacroValidation \
  ARCHS=arm64

# Previews build in their own products folder: the pre-action must put the Kotlin framework and the
# string bundle there too, or the canvas fails with "Unable to resolve module dependency".
preview_products="$derived_data/Build/Intermediates.noindex/Previews/iphonesimulator/$scheme/Products/Debug-iphonesimulator"
for item in TvManiac.framework/Modules/module.modulemap tv-maniac.i18n:generator.bundle/Contents/Info.plist; do
  [ -f "$preview_products/$item" ] || { echo "error: no $item in $preview_products" >&2; exit 1; }
done
echo "Preview products: $preview_products"
