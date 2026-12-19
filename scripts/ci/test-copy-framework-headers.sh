#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/copy-framework-headers.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0

check() { if eval "$2"; then echo "PASS $1"; else echo "FAIL $1"; fail=1; fi; }

for name in One Two; do
  mkdir -p "$work/in/$name.framework/Headers" "$work/in/$name.framework/Modules"
  echo header > "$work/in/$name.framework/Headers/$name.h"
  echo map > "$work/in/$name.framework/Modules/module.modulemap"
  echo plist > "$work/in/$name.framework/Info.plist"
  echo binary > "$work/in/$name.framework/$name"
done

bash "$script" "$work/out" "$work/in/One.framework" "$work/in/Two.framework"
check "copies the headers, module map and Info.plist of each framework" '[ -f "$work/out/One.framework/Headers/One.h" ] && [ -f "$work/out/Two.framework/Modules/module.modulemap" ] && [ -f "$work/out/Two.framework/Info.plist" ]'
check "records the commit it was built from" '[ "$(cat "$work/out/commit")" = "$(git rev-parse HEAD)" ]'
check "copies no binary" '[ ! -e "$work/out/One.framework/One" ] && [ ! -e "$work/out/Two.framework/Two" ]'
check "fails with no framework" '! bash "$script" "$work/none" 2>/dev/null'
check "fails when a framework has no Headers" '! bash "$script" "$work/bad" "$work/in/Missing.framework" 2>/dev/null'
exit $fail
