#!/usr/bin/env bash
set -euo pipefail

apk=app/build/outputs/apk/release/app-release.apk
aab=app/build/outputs/bundle/release/app-release.aab
analyzer="${ANDROID_HOME:?}/cmdline-tools/latest/bin/apkanalyzer"

printf 'download,%s\napk,%s\naab,%s\n' "$("$analyzer" apk download-size "$apk")" "$("$analyzer" apk file-size "$apk")" "$(wc -c < "$aab" | tr -d ' ')" |
  python3 scripts/metrics/append.py size/android.json --event "${EVENT:?}" --commit "${GITHUB_SHA:?}"
