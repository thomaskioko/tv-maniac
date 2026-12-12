#!/usr/bin/env bash
# Moves the Bazel build to another Kotlin release: KOTLIN_VERSION in conventions.bzl, and
# KOTLIN_VERSION and each sha256 value in the rules_kmp patch. Usage: scripts/update-bazel-kotlin.sh 2.5.20
#
# It computes every value before it changes a file.
set -euo pipefail

new="${1:?usage: $0 <kotlin version>}"
patch="$(dirname "$0")/../bazel/patches/rules_kmp_kotlin_2_5_0.patch"
conventions="$(dirname "$0")/../bazel/rules/kmp/conventions.bzl"
old="$(sed -n 's/^+KOTLIN_VERSION = "\(.*\)"$/\1/p' "$patch")"
[ -n "$old" ] || { echo "error: no KOTLIN_VERSION line in $patch" >&2; exit 1; }
grep -q "^KOTLIN_VERSION = \"$old\"$" "$conventions" || { echo "error: KOTLIN_VERSION in $conventions is not $old, the version of $patch" >&2; exit 1; }
for file in "$patch" "$conventions"; do
  [ -w "$file" ] || { echo "error: cannot write $file" >&2; exit 1; }
done
download="$(mktemp)" patch_new="$(mktemp)" conventions_new="$(mktemp)"
trap 'rm -f "$download" "$patch_new" "$conventions_new"' EXIT

sha() {
  curl -fsSL -o "$download" "$1" || { echo "error: cannot download $1; is it a release with a tag?" >&2; exit 1; }
  shasum -a 256 "$download" | cut -c1-64
}
release_sha() { sha "https://github.com/JetBrains/kotlin/releases/download/v$1/$2.sha256" >/dev/null && cut -c1-64 "$download"; }
source_sha() { sha "https://raw.githubusercontent.com/JetBrains/kotlin/v$1/$2"; }

edits=()
add_edit() {
  grep -q "^+.*$1" "$patch" || { echo "error: $1 ($3) is not in $patch" >&2; exit 1; }
  edits+=("/^+/s/$1/$2/g")
  echo "$3: $1 -> $2"
}

for file in kotlin-compiler-%s.zip kotlin-native-prebuilt-macos-aarch64-%s.tar.gz kotlin-native-prebuilt-linux-x86_64-%s.tar.gz; do
  # shellcheck disable=SC2059
  old_file="$(printf "$file" "$old")" new_file="$(printf "$file" "$new")"
  old_sha="$(release_sha "$old" "$old_file")"
  new_sha="$(release_sha "$new" "$new_file")"
  add_edit "$old_sha" "$new_sha" "$new_file"
done

# "added" lines hold a value of the patch; "context" lines keep the value of rules_kmp.
while read -r kind path; do
  old_sha="$(source_sha "$old" "$path")"
  new_sha="$(source_sha "$new" "$path")"
  if [ "$kind" = added ]; then
    add_edit "$old_sha" "$new_sha" "$path"
  elif [ "$old_sha" != "$new_sha" ]; then
    echo "error: $path changed in $new; add its hash to the hunks of kotlin/extensions.bzl in $patch" >&2
    exit 1
  fi
done < <(sed -n -e 's/^+ *"\([^"]*\.kt\)": "[0-9a-f]\{64\}".*/added \1/p' \
  -e 's/^  *"\([^"]*\.kt\)": "[0-9a-f]\{64\}".*/context \1/p' "$patch" | sort -u)

add_edit "KOTLIN_VERSION = \"$old\"" "KOTLIN_VERSION = \"$new\"" version.bzl
sed_args=()
for edit in "${edits[@]}"; do sed_args+=(-e "$edit"); done
sed "${sed_args[@]}" "$patch" > "$patch_new"
sed "s/^KOTLIN_VERSION = \"$old\"$/KOTLIN_VERSION = \"$new\"/" "$conventions" > "$conventions_new"
cat "$patch_new" > "$patch"
cat "$conventions_new" > "$conventions"
echo "conventions.bzl: KOTLIN_VERSION $old -> $new"
