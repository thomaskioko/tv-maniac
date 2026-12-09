#!/usr/bin/env bash
set -euo pipefail

: "${APP_PROPERTIES:?APP_PROPERTIES is not set}"

line_number=0
while IFS= read -r line; do
  line_number=$((line_number + 1))
  line="${line%$'\r'}"
  case "$line" in
    '' | '#'*) continue ;;
  esac
  if [[ ! "$line" =~ ^[A-Z][A-Z0-9_]*= ]]; then
    echo "::error::APP_PROPERTIES line ${line_number} is not KEY=value. Write each key as KEY=value, with no spaces around =, no quotes and no export."
    exit 1
  fi
  value="${line#*=}"
  if [[ "$value" == \"* || "$value" == \'* ]]; then
    echo "::error::APP_PROPERTIES line ${line_number} has a quoted value. Write the value without quotes."
    exit 1
  fi
  if [ -n "$value" ]; then
    echo "::add-mask::${value}"
  fi
done <<< "$APP_PROPERTIES"

printf '%s\n' "$APP_PROPERTIES" | tr -d '\r' >> local.properties
echo "Wrote $(grep -cE '^[A-Z][A-Z0-9_]*=' <<< "$APP_PROPERTIES") keys to local.properties"
