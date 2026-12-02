#!/usr/bin/env bash
set -euo pipefail
shopt -s nullglob

for framework in "$BUILT_PRODUCTS_DIR"/PackageFrameworks/*_PackageProduct.framework; do
  for bundle in "$BUILT_PRODUCTS_DIR"/tv-maniac.*.bundle; do
    rm -rf "${framework:?}/${bundle##*/}"
    cp -R "$bundle" "$framework/"
  done
done
