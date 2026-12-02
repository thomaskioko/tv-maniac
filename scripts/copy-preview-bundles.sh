#!/usr/bin/env bash
set -euo pipefail
shopt -s nullglob

build_dir="$(cd "$BUILT_PRODUCTS_DIR/../.." && pwd)"

for framework in "$BUILT_PRODUCTS_DIR"/PackageFrameworks/*_PackageProduct.framework \
  "$build_dir"/Intermediates.noindex/Previews/*/*/Products/*/PackageFrameworks/*_PackageProduct.framework; do
  products_dir="$(dirname "$(dirname "$framework")")"
  for bundle in "$products_dir"/tv-maniac.*.bundle; do
    rm -rf "${framework:?}/${bundle##*/}"
    cp -R "$bundle" "$framework/"
    echo "Preview bundle: $framework/${bundle##*/}"
  done
done
