#!/usr/bin/env bash
set -euo pipefail

archive="${1:-}"
if [ ! -f "$archive" ]; then
  echo "Usage: check-bazel-spm-artifact.sh <tar of the files that the resolve job wrote>" >&2
  exit 1
fi

names="$(tar -tf "$archive")"
listing="$(tar -tvf "$archive")"
if [ -z "$names" ]; then
  echo "$archive holds no file" >&2
  exit 1
fi

refused=""
while IFS= read -r name; do
  if [[ "$name" == *..* ]] || ! [[ "$name" =~ ^bazel/spm/[A-Za-z0-9_.-]+$ ]]; then
    refused="$refused$name"$'\n'
  fi
done <<< "$names"
if [ -n "$refused" ]; then
  printf 'Refused, because only files in bazel/spm/ may change:\n%s' "$refused" >&2
  exit 1
fi

if grep -qv '^-' <<< "$listing"; then
  echo "Refused, because $archive holds an entry that is not a regular file:" >&2
  grep -v '^-' <<< "$listing" >&2
  exit 1
fi
