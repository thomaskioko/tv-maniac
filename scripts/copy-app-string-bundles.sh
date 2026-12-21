#!/bin/sh
set -eu

case "$PLATFORM_NAME" in
  iphoneos) kotlin_target=iosArm64 ;;
  iphonesimulator) kotlin_target=iosSimulatorArm64 ;;
  *) echo "error: No Kotlin target for platform $PLATFORM_NAME"; exit 1 ;;
esac

build_type="$(echo "$CONFIGURATION" | tr '[:upper:]' '[:lower:]')"
link_dir="$(cd "$(dirname "$0")/.." && pwd)/ios-framework/build/bin/$kotlin_target/${build_type}Framework"
app_dir="$BUILT_PRODUCTS_DIR/$CONTENTS_FOLDER_PATH"

copied=0
for bundle in "$link_dir"/tv-maniac.*.bundle; do
  [ -d "$bundle" ] || continue
  rm -rf "${app_dir:?}/${bundle##*/}"
  cp -R "$bundle" "$app_dir/"
  copied=$((copied + 1))
done

if [ "$copied" -eq 0 ]; then
  echo "error: No string bundle in $link_dir. The scheme pre-action links the Kotlin framework and writes it there."
  exit 1
fi

rm -rf "$app_dir/tv-maniac.i18n:generator.bundle/Contents/Resources/Base.lproj"
