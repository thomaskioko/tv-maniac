#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
export PATH="$temp:$PATH" GITHUB_REPOSITORY=org/app GITHUB_REPOSITORY_OWNER=org GITHUB_OUTPUT="$temp/output"
cat > "$temp/gh" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
case "$*" in
  'api --method GET repos/org/app/pulls -f state=open -f head=org:renovate/kotlin')
    printf '[{"number":71,"user":{"login":"%s"},"head":{"ref":"renovate/kotlin","repo":{"full_name":"%s"},"sha":"%s"}}]\n' "$author" "$repo" "$head" ;;
  'api repos/org/app/actions/runs/820/attempts/2/jobs?per_page=100')
    printf '{"jobs":[{"name":"%s","conclusion":"%s"}]}\n' "$job" "$result" ;;
  'api --paginate repos/org/app/pulls/71/files?per_page=100 --jq '*)
    echo "$files" ;;
  *) echo "Unexpected gh invocation $*" >&2; exit 1 ;;
esac
EOF
chmod +x "$temp/gh"

check() {
  local expected=$1
  shift
  : > "$GITHUB_OUTPUT"
  bash scripts/ci/should-update-bazel-pins.sh "$branch" current 820 2
  [[ "$(cat "$GITHUB_OUTPUT")" == "$expected" ]] || { echo "FAIL $*"; exit 1; }
  echo "PASS $*"
}

export author='renovate[bot]' head=current repo=org/app job=lint result=failure files=README.md
branch=renovate/kotlin
check "" "ignore unrelated failures"
job=bazel-build-files-check check update=true "a BUILD check failed"
job=bazel-android-check check update=true "the Android check failed"
job=bazel-android-check result=cancelled check "" "a check was cancelled"
files=MODULE.bazel check update=true "the module changed"
files=.bazelversion check update=true "the Bazel version changed"
files=MODULE.bazel.lock check "" "only the lock changed"
files=MODULE.bazel
branch=feature/other check "" "skip other branches"
repo=fork/app check "" "skip a fork"
head=old check "" "skip a stale PR"
author=developer check "" "skip a developer branch with the Renovate prefix"
