#!/usr/bin/env bash
set -euo pipefail

[ "${ACTION:-}" = "clean" ] && exit 0

: "${BUILT_PRODUCTS_DIR:?run this script from an Xcode scheme pre-action}"

cd "$(dirname "$0")/.."

# The Kotlin targets of the Bazel build are for arm64 only (_TARGETS in bazel/defs.bzl).
case "${PLATFORM_NAME:-iphonesimulator}" in
  iphonesimulator) target=ios_simulator_arm64 ;;
  iphoneos) target=ios_arm64 ;;
  *) echo "error: the Bazel build has no Kotlin framework for $PLATFORM_NAME" >&2; exit 1 ;;
esac

# Xcode starts scheme actions without the PATH of the shell.
export PATH="$PATH:/opt/homebrew/bin:/usr/local/bin"

mode=()
[ "${CONFIGURATION:-Debug}" = "Release" ] && mode=(-c opt)

targets=(
  "//ios-framework:TvManiac_$target"
  "//core/test-tags:TvManiacTestTags_$target"
  //i18n/generator:moko_lproj
  //i18n/generator:moko_bundle_plist
)
bazel build ${mode[@]+"${mode[@]}"} "${targets[@]}" < /dev/null
files="$(bazel cquery ${mode[@]+"${mode[@]}"} --output=files "set(${targets[*]})" 2>/dev/null)"

# Previews build in their own products folder, which the pre-action is not told about. The folder
# and the string bundle match gradle/xcode-preview-link.gradle.kts.
products_dir="$(basename "$BUILT_PRODUCTS_DIR")"
preview_dir="${BUILT_PRODUCTS_DIR%/Products/*}/Intermediates.noindex/Previews/${products_dir##*-}/${SCHEME_NAME:-$PRODUCT_NAME}/Products/$products_dir"
mkdir -p "$BUILT_PRODUCTS_DIR" "$preview_dir"

# Bazel outputs are read-only, so each copy replaces the last one.
while read -r framework; do
  destination="$BUILT_PRODUCTS_DIR/$(basename "$framework")"
  rm -rf "$destination"
  cp -R "$framework" "$destination"
  chmod -R u+w "$destination"
  ln -sfn "$destination" "$preview_dir/$(basename "$framework")"
  echo "Kotlin framework: $destination"
done < <(sed -n 's|\(.*\.framework\)/Info\.plist$|\1|p' <<< "$files")

bundle="$preview_dir/tv-maniac.i18n:generator.bundle"
rm -rf "$bundle"
mkdir -p "$bundle/Contents/Resources"
cp "$(grep '/moko_bundle/Info\.plist$' <<< "$files")" "$bundle/Contents/Info.plist"
while read -r lproj; do
  cp -R "$lproj" "$bundle/Contents/Resources/"
done < <(sed -n 's|\(.*/moko_lproj/[^/]*\.lproj\)/.*|\1|p' <<< "$files" | sort -u)
chmod -R u+w "$bundle"
echo "Preview string bundle: $bundle"
