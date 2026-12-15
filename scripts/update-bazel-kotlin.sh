#!/usr/bin/env bash
# Moves the Bazel build to another Kotlin release: KOTLIN_VERSION in conventions.bzl, and the version and
# each sha256 value of the kotlin.release tag in MODULE.bazel. Usage: scripts/update-bazel-kotlin.sh 2.5.20
#
# It computes every value before it changes a file.
set -euo pipefail

new="${1:?usage: $0 <kotlin version>}"
module="$(dirname "$0")/../MODULE.bazel"
conventions="$(dirname "$0")/../bazel/rules/kmp/conventions.bzl"
tag_range='/^kotlin\.release(/,/^)/'
tag="$(sed -n "${tag_range}p" "$module")"
[ -n "$tag" ] || { echo "error: no kotlin.release tag in $module" >&2; exit 1; }
old="$(sed -n 's/^    version = "\(.*\)",$/\1/p' <<<"$tag")"
[ -n "$old" ] || { echo "error: no version in the kotlin.release tag of $module" >&2; exit 1; }
grep -q "^KOTLIN_VERSION = \"$old\"$" "$conventions" || { echo "error: KOTLIN_VERSION in $conventions is not $old, the version of $module" >&2; exit 1; }
for file in "$module" "$conventions"; do
  [ -w "$file" ] || { echo "error: cannot write $file" >&2; exit 1; }
done
download="$(mktemp)" module_new="$(mktemp)" conventions_new="$(mktemp)"
trap 'rm -f "$download" "$module_new" "$conventions_new"' EXIT

sha() {
  curl -fsSL -o "$download" "$1" || { echo "error: cannot download $1; is it a release with a tag?" >&2; exit 1; }
  shasum -a 256 "$download" | cut -c1-64
}
release_sha() { sha "https://github.com/JetBrains/kotlin/releases/download/v$1/$2.sha256" >/dev/null && cut -c1-64 "$download"; }
source_sha() { sha "https://raw.githubusercontent.com/JetBrains/kotlin/v$1/$2"; }

edits=()
add_edit() {
  grep -qE "^ *$1" <<<"$tag" || { echo "error: $3 is not in the kotlin.release tag of $module" >&2; exit 1; }
  edits+=("${tag_range}s|^\\( *$1\\)[0-9a-f]\\{64\\}\"|\\1$2\"|")
  echo "$3: $2"
}

edits+=("${tag_range}s|^\\(    version = \"\\).*\"|\\1$new\"|")
echo "version: $old -> $new"

while read -r key file; do
  # shellcheck disable=SC2059
  new_file="$(printf "$file" "$new")"
  new_sha="$(release_sha "$new" "$new_file")"
  add_edit "$key = \"" "$new_sha" "$new_file"
done <<'EOF'
compiler_sha256 kotlin-compiler-%s.zip
macos_aarch64_sha256 kotlin-native-prebuilt-macos-aarch64-%s.tar.gz
linux_x86_64_sha256 kotlin-native-prebuilt-linux-x86_64-%s.tar.gz
EOF

while read -r path; do
  new_sha="$(source_sha "$new" "$path")"
  add_edit "\"${path//./\\.}\": \"" "$new_sha" "$path"
done < <(sed -n 's/^ *"\([^"]*\.kt\)": "[0-9a-f]\{64\}".*/\1/p' <<<"$tag")

sed_args=()
for edit in "${edits[@]}"; do sed_args+=(-e "$edit"); done
sed "${sed_args[@]}" "$module" > "$module_new"
sed "s/^KOTLIN_VERSION = \"$old\"$/KOTLIN_VERSION = \"$new\"/" "$conventions" > "$conventions_new"
cat "$module_new" > "$module"
cat "$conventions_new" > "$conventions"
echo "conventions.bzl: KOTLIN_VERSION $old -> $new"
