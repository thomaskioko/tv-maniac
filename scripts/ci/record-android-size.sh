#!/usr/bin/env bash
set -euo pipefail

apk=app/build/outputs/apk/release/app-release.apk
analyzer="${ANDROID_HOME:?}/cmdline-tools/latest/bin/apkanalyzer"

printf 'download,%s\napk,%s\n' "$("$analyzer" apk download-size "$apk")" "$("$analyzer" apk file-size "$apk")" |
  python3 scripts/metrics/append.py size/android.json --event "${EVENT:?}" --commit "${GITHUB_SHA:?}"
