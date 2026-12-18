#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/update-bazel-kotlin.sh"
module_source="$(cd "$(dirname "$0")/.." && pwd)/MODULE.bazel"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
mkdir -p "$work/repo/scripts" "$work/repo/bazel/rules/kmp" "$work/bin"
cp "$script" "$work/repo/scripts/"
sed -n '/^kotlin\.release(/,/^)/p' "$module_source" > "$work/tag"
old="$(sed -n 's/^    version = "\(.*\)",$/\1/p' "$work/tag")"
cat > "$work/bin/curl" <<'EOF'
#!/usr/bin/env bash
while [ $# -gt 1 ]; do [ "$1" = -o ] && output="$2"; shift; done
printf '%s' "$1" | shasum -a 256 | cut -c1-64 > "$output"
EOF
chmod +x "$work/bin/curl"
fail=0

run() {
  sed "$1" "$work/tag" > "$work/repo/MODULE.bazel"
  printf 'KOTLIN_VERSION = "%s"\n' "${2:-$old}" > "$work/repo/bazel/rules/kmp/conventions.bzl"
  cp "$work/repo/MODULE.bazel" "$work/module_before"
  cp "$work/repo/bazel/rules/kmp/conventions.bzl" "$work/conventions_before"
  PATH="$work/bin:$PATH" bash "$work/repo/scripts/update-bazel-kotlin.sh" 9.9.9 > "$work/output" 2>&1
}

expect_error() {
  local name="$1" edit="$2" version="${3:-}"
  run "$edit" "$version"
  local code=$?
  if [ "$code" = 1 ] && cmp -s "$work/module_before" "$work/repo/MODULE.bazel" \
    && cmp -s "$work/conventions_before" "$work/repo/bazel/rules/kmp/conventions.bzl" && grep -q "^error: " "$work/output"; then
    echo "PASS $name"
  else
    echo "FAIL $name: exit $code, $(head -1 "$work/output")"; fail=1
  fi
}

expect_error "single-quoted source path" "s|\"\(native/utils/src/org/jetbrains/kotlin/konan/target/Apple\.kt\)\"|'\1'|"
expect_error "short checksum" '/compiler_sha256/s/[0-9a-f]\{64\}/abc123/'
expect_error "upper-case checksum" '/macos_aarch64_sha256/{s/macos_aarch64_sha256/MACOS_KEY/;y/abcdef/ABCDEF/;s/MACOS_KEY/macos_aarch64_sha256/;}'
expect_error "missing linux_x86_64_sha256" '/linux_x86_64_sha256/d'
expect_error "two version lines" '/^    version = /p'
expect_error "a sixth source entry" '/Platform\.kt/{p;s/Platform\.kt/Extra.kt/;}'
expect_error "a sixth source entry with no space after the colon" '/Platform\.kt/{p;s/"native.*Platform\.kt":/"Extra.kt":/;s/: "/:"/;}'
expect_error "short source checksum" '/Apple\.kt/s/[0-9a-f]\{64\}/abc123/'
expect_error "conventions.bzl on another version" 's/^//' 0.0.1

run 's/^//'
code=$?
expected_compiler="$(printf '%s' "https://github.com/JetBrains/kotlin/releases/download/v9.9.9/kotlin-compiler-9.9.9.zip.sha256" | shasum -a 256 | cut -c1-64)"
if [ "$code" = 0 ] && grep -q '^    version = "9.9.9",$' "$work/repo/MODULE.bazel" \
  && grep -q "compiler_sha256 = \"$expected_compiler\"," "$work/repo/MODULE.bazel" \
  && [ "$(grep -cE '"[0-9a-f]{64}",$' "$work/repo/MODULE.bazel")" = "$(grep -cE '"[0-9a-f]{64}",$' "$work/tag")" ] \
  && ! grep -qFf <(grep -oE '[0-9a-f]{64}' "$work/tag") "$work/repo/MODULE.bazel" \
  && grep -qx 'KOTLIN_VERSION = "9.9.9"' "$work/repo/bazel/rules/kmp/conventions.bzl"; then
  echo "PASS a valid tag moves the version and every checksum"
else
  echo "FAIL a valid tag: exit $code, $(head -1 "$work/output")"; fail=1
fi
exit $fail
