#!/usr/bin/env bash
set -euo pipefail

[ "${ACTION:-}" = "clean" ] && exit 0

: "${BUILT_PRODUCTS_DIR:?run this script from an Xcode scheme pre-action}"

cd "$(dirname "$0")/.."

# The Kotlin targets of the Bazel build are for the arm64 simulator only (_TARGET in bazel/defs.bzl).
if [ "${PLATFORM_NAME:-iphonesimulator}" != "iphonesimulator" ]; then
  echo "error: the Bazel build has the Kotlin framework for the arm64 simulator only, not for $PLATFORM_NAME" >&2
  exit 1
fi

# Xcode starts scheme actions without the PATH of the shell.
export PATH="$PATH:/opt/homebrew/bin:/usr/local/bin"

mode=()
[ "${CONFIGURATION:-Debug}" = "Release" ] && mode=(-c opt)

mkdir -p "$BUILT_PRODUCTS_DIR"
targets=(//ios-framework:TvManiac //core/test-tags:TvManiacTestTags)
bazel build ${mode[@]+"${mode[@]}"} "${targets[@]}" < /dev/null

# Bazel outputs are read-only, so each copy replaces the last one.
bazel cquery ${mode[@]+"${mode[@]}"} --output=files "set(${targets[*]})" 2>/dev/null |
  sed -n 's|/Info\.plist$||p' |
  while read -r framework; do
    destination="$BUILT_PRODUCTS_DIR/$(basename "$framework")"
    rm -rf "$destination"
    cp -R "$framework" "$destination"
    chmod -R u+w "$destination"
    echo "Kotlin framework: $destination"
  done
