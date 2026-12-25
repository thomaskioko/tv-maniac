#!/usr/bin/env bash
# Runs write-bazel-xcode-config.sh against a fake Xcode, once for a minor and once for a patch release.
set -euo pipefail

script=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/write-bazel-xcode-config.sh
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
contents=$temp/Xcode.app/Contents
export DEVELOPER_DIR=$contents/Developer

plist() {
  mkdir -p "$(dirname "$1")"
  /usr/libexec/PlistBuddy -c "Add :$2 string $3" "$1" > /dev/null
}

check() {
  local version=$1 expected=$2 aliases=$3
  rm -rf "$contents" "$temp/out" "$temp/bazelrc"
  plist "$contents/version.plist" CFBundleShortVersionString "$version"
  plist "$contents/version.plist" ProductBuildVersion 27B52
  local sdk=1
  for platform in iPhoneOS MacOSX AppleTVOS XROS WatchOS; do
    plist "$DEVELOPER_DIR/Platforms/$platform.platform/Developer/SDKs/$platform.sdk/SDKSettings.plist" Version "$sdk.0"
    sdk=$((sdk + 1))
  done
  printf "common --show_timestamps" > "$temp/bazelrc"
  bash "$script" "$temp/out" "$temp/bazelrc"
  local build=$temp/out/BUILD.bazel
  grep -Fq "    version = \"$expected\"," "$build"
  grep -Fq "    aliases = [$aliases]," "$build"
  grep -Fq 'default_ios_sdk_version = "1.0"' "$build"
  grep -Fq 'default_macos_sdk_version = "2.0"' "$build"
  grep -Fq 'default_watchos_sdk_version = "5.0"' "$build"
  test -f "$temp/out/REPO.bazel"
  grep -Fxq "common --show_timestamps" "$temp/bazelrc"
  test "$(grep -c '^common --override_repository=.*local_config_xcode=/.*/out$' "$temp/bazelrc")" = 2
}

check 27.2 27.2.0.27B52 '"27B52", "27.2.0", "27.2.0.27B52", "27.2", "27"'
check 27.2.1 27.2.1.27B52 '"27B52", "27.2.1", "27.2.1.27B52", "27.2", "27"'

rm "$contents/version.plist"
if bash "$script" "$temp/out" "$temp/bazelrc" 2> /dev/null; then
  echo "Expected a failure without version.plist" >&2
  exit 1
fi
echo "All tests passed"
