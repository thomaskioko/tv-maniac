#!/usr/bin/env bash
set -uo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"; script="$root/scripts/generate-swift-string-keys.py"; dir=$(mktemp -d); trap 'rm -rf "$dir"' EXIT
mkdir "$dir/base"
printf '<resources>\n<string name="b_key"/>\n<string name="a_key"/>\n<string name="default"/>\n</resources>\n' > "$dir/base/strings.xml"
printf '<resources>\n<plurals name="item_count"/>\n</resources>\n' > "$dir/base/plurals.xml"
fail=0
expect() {
  local want="$1" label="$2"; shift 2; local got
  python3 "$script" --resources "$dir/base" --output "$dir/Keys.swift" "$@" > /dev/null 2>&1; got=$?
  if [ "$got" = "$want" ]; then echo "PASS $label -> $got"; else echo "FAIL $label -> $got, want $want"; fail=1; fi
}
expect 1 "check with no file" --check
expect 0 "generate"
expect 0 "check right after generate" --check
grep -q '^    case a_key$' "$dir/Keys.swift" && grep -q '^    case `default`$' "$dir/Keys.swift" && grep -q '^public enum PluralKey: String {$' "$dir/Keys.swift" \
  && echo "PASS cases, keyword escape and plural enum" || { echo "FAIL generated content"; fail=1; }
[ "$(grep -n 'case a_key' "$dir/Keys.swift" | cut -d: -f1)" -lt "$(grep -n 'case b_key' "$dir/Keys.swift" | cut -d: -f1)" ] \
  && echo "PASS sorted" || { echo "FAIL sorted"; fail=1; }
printf '<resources>\n<string name="b_key"/>\n<string name="a_key"/>\n<string name="default"/>\n<string name="new_key"/>\n</resources>\n' > "$dir/base/strings.xml"
expect 1 "check after a key is added" --check
printf "<resources>\n<!-- <string name=\"app_name\">App</string> -->\n<string name='quoted_key'/>\n</resources>\n" > "$dir/base/strings.xml"
expect 0 "generate with a single-quoted key and a commented-out key"
grep -q '^    case quoted_key$' "$dir/Keys.swift" && echo "PASS single-quoted key is found" || { echo "FAIL single-quoted key is found"; fail=1; }
grep -q 'app_name' "$dir/Keys.swift" && { echo "FAIL commented-out key is skipped"; fail=1; } || echo "PASS commented-out key is skipped"
printf "<resources>\n<string name='quoted_key'/>\n<string name='another_key'/>\n</resources>\n" > "$dir/base/strings.xml"
expect 1 "check after a single-quoted key is added" --check
expect 0 "generate again"
printf "<resources>\n<string name='quoted_key'/>\n<string name='another_key'/>\n<!-- <string name=\"hidden_key\"/> -->\n</resources>\n" > "$dir/base/strings.xml"
expect 0 "check after a commented-out key is added" --check
python3 "$root/scripts/generate-swift-string-keys.py" --check > /dev/null 2>&1 \
  && echo "PASS checked-in file is current" || { echo "FAIL checked-in file is current"; fail=1; }
exit $fail
