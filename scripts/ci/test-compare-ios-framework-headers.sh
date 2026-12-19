#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/compare-ios-framework-headers.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0
mkdir -p "$work/bin"

cat > "$work/bin/gh" <<'GH'
#!/usr/bin/env bash
echo "$*" >> "$GH_LOG"
case "$1" in
  api)
    [ -n "${API_FAILS:-}" ] && { echo "HTTP 503" >&2; exit 1; }
    name=$(sed 's/.*name=\([a-z-]*\).*/\1/' <<< "$*")
    pages="$name-1.json"
    case "$*" in *--paginate*) pages="$name-*.json" ;; esac
    while [ "$1" != "--jq" ]; do shift; done
    for page in "$PAGES"/$pages; do
      if [ -e "$page" ]; then jq -r "$2" "$page"; fi
    done ;;
  run)
    dir=$(echo "$*" | sed 's/.*--dir \([^ ]*\).*/\1/')
    for name in TvManiac TvManiacTestTags; do
      mkdir -p "$dir/$name.framework/Headers" "$dir/$name.framework/Modules"
      echo "@interface $name" > "$dir/$name.framework/Headers/$name.h"
      echo "framework module $name" > "$dir/$name.framework/Modules/module.modulemap"
      printf '<?xml version="1.0" encoding="UTF-8"?>\n<plist version="1.0"><dict><key>CFBundleName</key><string>%s</string></dict></plist>\n' "$name" > "$dir/$name.framework/Info.plist"
      if [ -n "${HEADER_EXTRA:-}" ]; then case "$*" in *bazel-ios*) echo "$HEADER_EXTRA" >> "$dir/$name.framework/Headers/$name.h" ;; esac; fi
    done
    case "$*" in *bazel-ios*) echo "${BAZEL_COMMIT:-merge-1}" > "$dir/commit" ;; *) echo merge-1 > "$dir/commit" ;; esac ;;
esac
GH
chmod +x "$work/bin/gh"

artifact() { printf '{"id":%s,"created_at":"%s","expired":%s,"workflow_run":{"id":%s,"head_sha":"%s"}}' "$1" "$2" "$3" "$4" "$5"; }
page() { mkdir -p "$work/pages"; local file="$work/pages/$1.json"; shift; local IFS=,; echo "{\"artifacts\":[$*]}" > "$file"; }
reset_pages() { rm -rf "$work/pages"; }

expect() {
  local want=$1 name=$2 output got
  : > "$work/gh.log"
  output=$(env PATH="$work/bin:$PATH" GH_LOG="$work/gh.log" PAGES="$work/pages" GITHUB_REPOSITORY=owner/repo "${@:3}" bash "$script" abc123 2>&1)
  got=$?
  if [ "$got" = "$want" ]; then echo "PASS $name -> $got"; else echo "FAIL $name -> $got, want $want"; sed 's/^/    /' <<< "$output"; fail=1; fi
  LAST="$output"
}
check() { if eval "$2"; then echo "PASS $1"; else echo "FAIL $1"; fail=1; fi; }
downloaded() { grep -q "run download $1 .*$2" "$work/gh.log"; }

page gradle-ios-framework-headers-1 "$(artifact 11 2026-12-19T10:00:00Z false 1 abc123)"
page bazel-ios-framework-headers-1 "$(artifact 21 2026-12-19T10:05:00Z false 2 abc123)"
expect 0 "same headers in both runs"
check "downloads from the run of each artifact" "downloaded 1 gradle-ios && downloaded 2 bazel-ios"
expect 1 "a Bazel header differs" HEADER_EXTRA="// other"

reset_pages
page gradle-ios-framework-headers-1 "$(artifact 11 2026-12-19T10:00:00Z false 1 abc123)" "$(artifact 12 2026-12-19T11:00:00Z false 3 other)"
page bazel-ios-framework-headers-1 "$(artifact 21 2026-12-19T09:00:00Z false 2 abc123)" "$(artifact 22 2026-12-19T12:00:00Z true 4 abc123)"
page bazel-ios-framework-headers-2 "$(artifact 23 2026-12-19T10:30:00Z false 5 abc123)"
expect 0 "artifacts of other commits, expired ones and a second page"
check "takes the newest live artifact of the commit from any page" "downloaded 1 gradle-ios && downloaded 5 bazel-ios"

reset_pages
page gradle-ios-framework-headers-1 "$(artifact 11 2026-12-19T10:00:00Z false 1 abc123)"
expect 0 "no Bazel headers yet"
check "says the Bazel headers are missing" "grep -q 'No bazel-ios-framework-headers' <<< \"\$LAST\""
check "downloads nothing with one side missing" "! grep -q 'run download' '$work/gh.log'"

reset_pages
page bazel-ios-framework-headers-1 "$(artifact 21 2026-12-19T10:05:00Z false 2 abc123)"
expect 0 "no Gradle headers, as when build-ios was skipped"

reset_pages
page gradle-ios-framework-headers-1 "$(artifact 11 2026-12-19T10:00:00Z false 1 abc123)"
page bazel-ios-framework-headers-1 "$(artifact 21 2026-12-19T10:05:00Z false 2 abc123)"
expect 0 "the two headers come from different merge commits" HEADER_EXTRA="// other" BAZEL_COMMIT=merge-0
check "says the builds differ instead of comparing" "grep -q 'different builds, merge-1 and merge-0' <<< \"\$LAST\""
expect 1 "the artifact lookup fails" API_FAILS=1
exit $fail
