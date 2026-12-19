#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/compare-ios-framework-headers.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0
mkdir -p "$work/bin"

cat > "$work/bin/gh" <<'GH'
#!/usr/bin/env bash
echo "$*" >> "$GH_LOG"
case "$1 $2" in
  "run list")
    case "$*" in *ci.yml*) echo "$CI_RUN" ;; *) echo "$BAZEL_RUN" ;; esac ;;
  "api repos/"*)
    case "$2" in *"/runs/1/"*) echo "$CI_ARTIFACT" ;; *) echo "$BAZEL_ARTIFACT" ;; esac ;;
  "run download")
    dir=$(echo "$*" | sed 's/.*--dir \([^ ]*\).*/\1/')
    for name in TvManiac TvManiacTestTags; do
      mkdir -p "$dir/$name.framework/Headers" "$dir/$name.framework/Modules"
      echo "@interface $name" > "$dir/$name.framework/Headers/$name.h"
      echo "framework module $name" > "$dir/$name.framework/Modules/module.modulemap"
      printf '<?xml version="1.0" encoding="UTF-8"?>\n<plist version="1.0"><dict><key>CFBundleName</key><string>%s</string></dict></plist>\n' "$name" > "$dir/$name.framework/Info.plist"
      if [ -n "${HEADER_EXTRA:-}" ]; then case "$*" in *bazel-ios*) echo "$HEADER_EXTRA" >> "$dir/$name.framework/Headers/$name.h" ;; esac; fi
    done ;;
esac
GH
chmod +x "$work/bin/gh"

expect() {
  local want=$1 name=$2 output
  : > "$work/gh.log"
  output=$(env PATH="$work/bin:$PATH" GH_LOG="$work/gh.log" GITHUB_REPOSITORY=owner/repo "${@:3}" bash "$script" abc123 2>&1)
  local got=$?
  if [ "$got" = "$want" ]; then echo "PASS $name -> $got"; else echo "FAIL $name -> $got, want $want"; sed 's/^/    /' <<< "$output"; fail=1; fi
  LAST="$output"
}

both=(CI_RUN="1 completed" BAZEL_RUN="2 completed" CI_ARTIFACT=gradle-ios-framework-headers BAZEL_ARTIFACT=bazel-ios-framework-headers)

expect 0 "same headers in both runs" "${both[@]}"
grep -q -- '--commit abc123' "$work/gh.log" && echo "PASS looks up the runs of the commit" || { echo "FAIL commit lookup"; fail=1; }
expect 1 "a Bazel header differs" "${both[@]}" HEADER_EXTRA="// other"
expect 0 "the Bazel run still running" CI_RUN="1 completed" BAZEL_RUN="2 in_progress" CI_ARTIFACT=gradle-ios-framework-headers
grep -q 'is in_progress' <<< "$LAST" && echo "PASS says the compare runs again" || { echo "FAIL running notice"; fail=1; }
expect 0 "no Gradle headers, as when build-ios was skipped" CI_RUN="1 completed" BAZEL_RUN="2 completed" CI_ARTIFACT= BAZEL_ARTIFACT=bazel-ios-framework-headers
grep -q 'has no gradle-ios-framework-headers' <<< "$LAST" && echo "PASS says the artifact is missing" || { echo "FAIL missing notice"; fail=1; }
expect 0 "no Bazel run for the commit" CI_RUN="1 completed" BAZEL_RUN="null null" CI_ARTIFACT=gradle-ios-framework-headers
if grep -q 'run download' "$work/gh.log"; then echo "FAIL downloads with no Bazel run"; fail=1; else echo "PASS downloads nothing with no Bazel run"; fi
exit $fail
