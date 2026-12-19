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
    case "$*" in *gradle-ios*) printf '%b' "${GRADLE_RUNS:-}" ;; *) printf '%b' "${BAZEL_RUNS:-}" ;; esac ;;
  run)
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
  local want=$1 name=$2 output got
  : > "$work/gh.log"
  output=$(env PATH="$work/bin:$PATH" GH_LOG="$work/gh.log" GITHUB_REPOSITORY=owner/repo "${@:3}" bash "$script" abc123 2>&1)
  got=$?
  if [ "$got" = "$want" ]; then echo "PASS $name -> $got"; else echo "FAIL $name -> $got, want $want"; sed 's/^/    /' <<< "$output"; fail=1; fi
  LAST="$output"
}
check() { if eval "$2"; then echo "PASS $1"; else echo "FAIL $1"; fail=1; fi; }

expect 0 "same headers in both runs" GRADLE_RUNS='1\n' BAZEL_RUNS='2\n'
check "filters the artifacts by the commit" "grep -qF 'head_sha == \"abc123\"' '$work/gh.log'"
check "downloads from the run of each artifact" "grep -q 'run download 1 .*gradle-ios' '$work/gh.log' && grep -q 'run download 2 .*bazel-ios' '$work/gh.log'"
expect 0 "a newer run of the commit has no artifact" GRADLE_RUNS='1\n' BAZEL_RUNS='7\n2\n'
check "takes the newest run that has the artifact" "grep -q 'run download 7 ' '$work/gh.log'"
expect 1 "a Bazel header differs" GRADLE_RUNS='1\n' BAZEL_RUNS='2\n' HEADER_EXTRA="// other"
expect 0 "no Bazel headers yet" GRADLE_RUNS='1\n' BAZEL_RUNS=''
check "says the Bazel headers are missing" "grep -q 'No bazel-ios-framework-headers' <<< \"\$LAST\""
check "downloads nothing with one side missing" "! grep -q 'run download' '$work/gh.log'"
expect 0 "no Gradle headers, as when build-ios was skipped" GRADLE_RUNS='' BAZEL_RUNS='2\n'
expect 1 "the artifact lookup fails" API_FAILS=1
exit $fail
