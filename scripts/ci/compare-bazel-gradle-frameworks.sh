#!/usr/bin/env bash
# Compares no binary: the link adds paths and a build id.
set -uo pipefail

gradle=$1
bazel=$2
status=0
plists=$(mktemp -d)
trap 'rm -rf "$plists"' EXIT

for folder in Headers Modules; do
  diff -r "$gradle/$folder" "$bazel/$folder" || status=1
done

as_xml() {
  python3 -I -c 'import plistlib, sys; sys.stdout.buffer.write(plistlib.dumps(plistlib.load(open(sys.argv[1], "rb"))))' "$1" > "$2"
}

if as_xml "$gradle/Info.plist" "$plists/gradle.plist" && as_xml "$bazel/Info.plist" "$plists/bazel.plist"; then
  diff "$plists/gradle.plist" "$plists/bazel.plist" || status=1
else
  status=1
fi

if [ "$status" = 0 ]; then echo "Same headers, module map and Info.plist: $(basename "$bazel")"; fi
exit $status
