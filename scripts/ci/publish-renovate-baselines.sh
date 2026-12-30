#!/usr/bin/env bash
# Keep the default branch checkout intact. Never run code from the PR with the push token.
set -euo pipefail

folder=${1:?expected the downloaded baselines}
scripts=$(dirname "$0")
pr=$(bash "$scripts/current-renovate-pr.sh" "$HEAD_REF" "$HEAD_SHA")
[[ -n "$pr" ]] || exit 0

git fetch --no-tags --depth=1 origin "$HEAD_SHA"
export GIT_INDEX_FILE="$RUNNER_TEMP/baseline-index"
git read-tree "$HEAD_SHA"

valid() {
    [[ -f "$1" && ! -L "$1" ]] || return 1
    case "$2" in
        MODULE.bazel.lock) jq -es 'length == 1 and (.[0] | has("lockFileVersion") and has("registryFileHashes"))' "$1" >/dev/null ;;
        bazel/generated.MODULE.bazel) grep -q '^maven\.artifact(' "$1" ;;
        bazel/maven_lock.json) jq -es 'length == 1 and (.[0] | has("artifacts"))' "$1" >/dev/null ;;
        bazel/android/app/maven_lock.json) bash "$scripts/check-bazel-pins-artifact.sh" "$(dirname "$1")" android ;;
        *) LC_ALL=C awk -F: 'NF != 3 || !length($1) || !length($2) || !length($3) || /[[:space:]]/ { exit 1 } END { if (!NR) exit 1 }' "$1" ;;
    esac
}

for path in app/dependencies/releaseRuntimeClasspath.txt ios-framework/dependencies/iosArm64CompileKlibraries.txt \
    MODULE.bazel.lock bazel/android/app/maven_lock.json bazel/generated.MODULE.bazel bazel/maven_lock.json; do
    file="$folder/$path"
    [[ -e "$file" || -L "$file" ]] || continue
    if ! valid "$file" "$path"; then
        echo "Invalid generated file: $path" >&2
        exit 1
    fi
    blob=$(git hash-object -w --no-filters "$file")
    git update-index --cacheinfo "100644,$blob,$path"
done

tree=$(git write-tree)
[[ "$tree" != "$(git rev-parse "$HEAD_SHA^{tree}")" ]] || exit 0
commit=$(git -c user.name='github-actions[bot]' \
    -c user.email='41898282+github-actions[bot]@users.noreply.github.com' \
    commit-tree "$tree" -p "$HEAD_SHA" -m 'chore(deps): Update the baselines and Bazel locks')

# Git can condition the update on the branch tip. Check the PR immediately before that update.
pr=$(bash "$scripts/current-renovate-pr.sh" "$HEAD_REF" "$HEAD_SHA")
[[ -n "$pr" ]] || exit 0
# The new commit has HEAD_SHA as its only parent. Never recreate a deleted branch.
git push --force-with-lease="refs/heads/$HEAD_REF:$HEAD_SHA" origin "$commit:refs/heads/$HEAD_REF" || {
    failure=$?
    status=0
    bash "$scripts/check-bazel-branch-head.sh" "$HEAD_REF" "$HEAD_SHA" || status=$?
    [[ "$status" == 1 ]] && exit 0
    exit "$failure"
}
