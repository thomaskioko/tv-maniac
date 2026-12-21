#!/usr/bin/env bash
set -euo pipefail

version=$(grep 'VERSION_NUMBER' version.txt | sed 's/.*= *//')
committed_build=$(grep 'BUILD_NUMBER' version.txt | sed 's/.*= *//')
IFS='.' read -r major minor patch <<< "$version"
base=$((major * 10000000 + minor * 100000 + patch * 1000))

store_build="${1-}"
if ! [[ "$store_build" =~ ^[0-9]+$ ]]; then
  echo "error: store build number '${store_build}' is not a number" >&2
  exit 1
fi

build=$(((store_build > committed_build ? store_build : committed_build) + 1))
used=$((build - base))
if ((used > 999)); then
  echo "error: build ${build} exceeds the 999 build-number slots for ${version} — cut a release first" >&2
  exit 1
fi

sed -i.bak "s/^BUILD_NUMBER.*/BUILD_NUMBER = ${build}/" version.txt
rm version.txt.bak

sha=$(git rev-parse --short HEAD)
echo "App version: ${version} (build ${build}, ${used} of 999 slots used, highest store build ${store_build}, ${sha})"

if [ -n "${GITHUB_OUTPUT:-}" ]; then
  {
    echo "version=${version}"
    echo "build=${build}"
  } >> "$GITHUB_OUTPUT"
fi

if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "**${version}** — build \`${build}\` (${used} of 999 slots used, \`${sha}\`)" >> "$GITHUB_STEP_SUMMARY"
fi
