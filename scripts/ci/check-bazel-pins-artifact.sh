#!/usr/bin/env bash
set -euo pipefail

folder="${1:-}"
if [ ! -d "$folder" ]; then
  echo "Usage: check-bazel-pins-artifact.sh <folder that holds only bazel-pins.tar>" >&2
  exit 1
fi

archive="$folder/bazel-pins.tar"
found="$(find "$folder" -mindepth 1 -maxdepth 1 | LC_ALL=C sort)"
if [ "$found" != "$archive" ] || [ -L "$archive" ] || [ ! -f "$archive" ]; then
  printf 'Refused, because %s must hold only the file bazel-pins.tar, and it holds:\n%s\n' "$folder" "$found" >&2
  exit 1
fi

names="$(tar -tf "$archive")"
listing="$(tar -tvf "$archive")"
if [ -z "$names" ]; then
  echo "$archive holds no file" >&2
  exit 1
fi

allowed="bazel/spm/Package.resolved
bazel/spm/Package.swift
bazel/spm/sentry.MODULE.bazel
bazel/generated.MODULE.bazel
bazel/maven_lock.json
MODULE.bazel.lock"
refused=""
while IFS= read -r name; do
  if ! grep -qxF -- "$name" <<< "$allowed"; then
    refused="${refused}refused: $name"$'\n'
  fi
done <<< "$names"
if [ -n "$refused" ]; then
  printf 'Refused, because only these files may change:\n%s\n%s' "$allowed" "$refused" >&2
  exit 1
fi

if grep -qv '^-' <<< "$listing"; then
  echo "Refused, because $archive holds an entry that is not a regular file:" >&2
  grep -v '^-' <<< "$listing" >&2
  exit 1
fi
