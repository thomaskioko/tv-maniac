#!/usr/bin/env bash
set -euo pipefail

: "${APP_PROPERTIES:?APP_PROPERTIES is not set}"

while IFS= read -r line; do
  value="${line#*=}"
  if [ -n "$value" ] && [ "$value" != "$line" ]; then
    echo "::add-mask::${value}"
  fi
done <<< "$APP_PROPERTIES"

printf '%s\n' "$APP_PROPERTIES" >> local.properties
echo "Wrote $(grep -c '=' <<< "$APP_PROPERTIES") keys to local.properties"
