#!/usr/bin/env bash
# Compares no binary: the link adds paths and a build id.
# Compares no header comments: only Gradle exports the KDoc, because in Bazel a KDoc change would compile Swift again.
set -uo pipefail

gradle=$1
bazel=$2
status=0
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

without_comments() {
  cp -R "$1/Headers" "$2" && chmod -R u+w "$2" && python3 -I - "$2" <<'PYTHON'
import pathlib, re, sys

for header in pathlib.Path(sys.argv[1]).rglob("*.h"):
    code = re.sub(r'("(?:\\.|[^"\\\n])*")|/\*.*?\*/', lambda match: match[1] or "", header.read_text(), flags=re.S)
    header.write_text("".join(line + "\n" for line in code.splitlines() if line.strip()))
PYTHON
}

if without_comments "$gradle" "$work/gradle" && without_comments "$bazel" "$work/bazel"; then
  diff -r "$work/gradle" "$work/bazel" || status=1
else
  status=1
fi
diff -r "$gradle/Modules" "$bazel/Modules" || status=1

as_xml() {
  python3 -I -c 'import plistlib, sys; sys.stdout.buffer.write(plistlib.dumps(plistlib.load(open(sys.argv[1], "rb"))))' "$1" > "$2"
}

if as_xml "$gradle/Info.plist" "$work/gradle.plist" && as_xml "$bazel/Info.plist" "$work/bazel.plist"; then
  diff "$work/gradle.plist" "$work/bazel.plist" || status=1
else
  status=1
fi

if [ "$status" = 0 ]; then echo "Same headers, module map and Info.plist: $(basename "$bazel")"; fi
exit $status
