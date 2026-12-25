#!/usr/bin/env bash
# Writes the Bazel description of the selected Xcode, and makes Bazel use it in place of its own lookup.
# The lookup runs xcodebuild for every Xcode of the runner image, two times, which takes about 30 s.
# The content is what xcode_configure.bzl of apple_support writes for one Xcode, so the action keys stay the same.
#
# Usage: write-bazel-xcode-config.sh <output directory> <bazelrc to add the overrides to>
set -euo pipefail

output=$1
bazelrc=$2
developer=${DEVELOPER_DIR:-$(xcode-select -p)}

value() { /usr/libexec/PlistBuddy -c "Print :$2" "$1"; }
sdk() { value "$developer/Platforms/$1.platform/Developer/SDKs/$1.sdk/SDKSettings.plist" Version; }

short=$(value "$developer/../version.plist" CFBundleShortVersionString)
build=$(value "$developer/../version.plist" ProductBuildVersion)
full=$short
while [[ $full != *.*.* ]]; do full+=.0; done
version=$full.$build
target=version${version//./_}

mkdir -p "$output"
output=$(cd "$output" && pwd)
touch "$output/REPO.bazel"
cat > "$output/BUILD.bazel" <<BUILD
load("@apple_support//xcode:available_xcodes.bzl", "available_xcodes")
load("@apple_support//xcode:xcode_config.bzl", "detected_xcodes", "xcode_config")
load("@apple_support//xcode:xcode_version.bzl", "xcode_version")

package(default_visibility = ["//visibility:public"])

detected_xcodes(
    name = "detected_xcodes",
    versions = ["$version"],
)

xcode_version(
    name = "$target",
    aliases = ["$build", "$full", "$version", "${full%.*}", "${full%%.*}"],
    default_ios_sdk_version = "$(sdk iPhoneOS)",
    default_macos_sdk_version = "$(sdk MacOSX)",
    default_tvos_sdk_version = "$(sdk AppleTVOS)",
    default_visionos_sdk_version = "$(sdk XROS)",
    default_watchos_sdk_version = "$(sdk WatchOS)",
    version = "$version",
)

xcode_config(
    name = "host_xcodes",
    default = ":$target",
    versions = [":$target"],
)

available_xcodes(
    name = "host_available_xcodes",
    default = ":$target",
    versions = [":$target"],
)
BUILD

# setup-bazel writes its bazelrc with no line break at the end.
echo >> "$bazelrc"
for owner in bazel_tools+ apple_support++; do
  echo "common --override_repository=${owner}xcode_configure_extension+local_config_xcode=$output" >> "$bazelrc"
done
echo "Bazel uses Xcode $version"
