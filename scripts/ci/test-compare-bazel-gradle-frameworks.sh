#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/compare-bazel-gradle-frameworks.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0

make_framework() {
  local dir=$1
  mkdir -p "$dir/Headers" "$dir/Modules"
  printf '@interface Demo\n@end\n' > "$dir/Headers/Demo.h"
  printf 'framework module Demo {\n  umbrella header "Demo.h"\n}\n' > "$dir/Modules/module.modulemap"
  printf '<?xml version="1.0" encoding="UTF-8"?>\n<plist version="1.0">\n<dict>\n  <key>CFBundleName</key>\n  <string>Demo</string>\n</dict>\n</plist>\n' > "$dir/Info.plist"
}

expect() {
  local want=$1 name=$2 change=$3
  rm -rf "$work/gradle.framework" "$work/bazel.framework"
  (set -e; make_framework "$work/gradle.framework"; make_framework "$work/bazel.framework"; eval "$change")
  local setup=$?
  if [ "$setup" != 0 ]; then echo "FAIL $name -> the fixture setup failed with $setup"; fail=1; return; fi
  bash "$script" "$work/gradle.framework" "$work/bazel.framework" > "$work/out.txt" 2>&1
  local got=$?
  if [ "$got" = "$want" ]; then echo "PASS $name -> $got"; else echo "FAIL $name -> $got, want $want"; sed 's/^/    /' "$work/out.txt"; fail=1; fi
}

expect 0 "same frameworks" ':'
expect 0 "plist in another format" 'python3 -I -c "import plistlib, sys; p = sys.argv[1]; d = plistlib.load(open(p, \"rb\")); open(p, \"wb\").write(plistlib.dumps(d, fmt=plistlib.FMT_BINARY))" "$work/bazel.framework/Info.plist"'
expect 1 "header differs" 'echo "// one line" >> "$work/bazel.framework/Headers/Demo.h"'
expect 0 "only a comment differs" 'printf "/**\n * Text.\n */\n@interface Demo\n@end\n" > "$work/gradle.framework/Headers/Demo.h"'
expect 0 "read-only headers" 'chmod -R a-w "$work/bazel.framework/Headers/Demo.h"'
expect 1 "code after a comment differs" 'printf "/** Text. */ @interface Other\n@end\n" > "$work/gradle.framework/Headers/Demo.h"'
expect 1 "comment marks inside a string differ" 'echo "@\"/* one */\"" >> "$work/gradle.framework/Headers/Demo.h"; echo "@\"/* two */\"" >> "$work/bazel.framework/Headers/Demo.h"'
expect 1 "module map differs" 'echo "// one line" >> "$work/bazel.framework/Modules/module.modulemap"'
expect 1 "plist differs" 'perl -pi -e "s/Demo<\/string>/Other<\/string>/" "$work/bazel.framework/Info.plist"'
expect 1 "two different plists that do not parse" 'printf "<plist><dict>" > "$work/gradle.framework/Info.plist"; printf "not a plist at all" > "$work/bazel.framework/Info.plist"'
expect 1 "both plists missing" 'rm "$work/gradle.framework/Info.plist" "$work/bazel.framework/Info.plist"'
expect 1 "header missing" 'rm "$work/bazel.framework/Headers/Demo.h"'
exit $fail
