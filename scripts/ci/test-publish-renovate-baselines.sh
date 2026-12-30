#!/usr/bin/env bash
# Exercise the publish step against a local remote with the same sparse checkout as CI.
set -euo pipefail
scripts=$(cd "$(dirname "$0")" && pwd)
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
export GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_NOSYSTEM=1
export RUNNER_TEMP="$temp" GITHUB_REPOSITORY=org/app GITHUB_REPOSITORY_OWNER=org HEAD_REF=renovate/work
export PATH="$temp:$PATH"
cat > "$temp/gh" <<'EOF'
#!/usr/bin/env bash
set -eu
[[ "$1" == api ]]
if [[ -f "$RUNNER_TEMP/closed" ]]; then
    echo '[]'
else
    if [[ -e "$RUNNER_TEMP/close-while-generating" ]]; then touch "$RUNNER_TEMP/closed"; fi
    printf '[{"number":71,"user":{"login":"renovate[bot]"},"head":{"ref":"renovate/work","repo":{"full_name":"org/app"},"sha":"%s"}}]\n' "$HEAD_SHA"
fi
EOF
chmod +x "$temp/gh"
android=app/dependencies/releaseRuntimeClasspath.txt
ios="ios-framework/dependencies/iosArm64CompileKlibraries.txt"
git init -q --bare -b main "$temp/remote"
git init -q -b main "$temp/source"
cd "$temp/source"
git remote add origin "$temp/remote"
mkdir -p app/dependencies ios-framework/dependencies scripts/ci bazel/android/app
echo old | tee MODULE.bazel.lock bazel/generated.MODULE.bazel bazel/maven_lock.json > bazel/android/app/maven_lock.json
echo 'org:android:1' > "$android"
echo 'org:ios:1' > "$ios"
echo main > scripts/ci/marker
git add "$android" "$ios" scripts/ci/marker MODULE.bazel.lock bazel
git -c user.name=test -c user.email=test@example.org commit -qm main
git push -q origin main
git switch -qc "$HEAD_REF"
echo branch > scripts/ci/marker
git -c user.name=test -c user.email=test@example.org commit -qam branch
git push -q origin "$HEAD_REF"
HEAD_SHA=$(git rev-parse HEAD)
export HEAD_SHA
cp -R app ios-framework "$temp"
source_root=$(cd "$scripts/../.." && pwd)
git clone -q --sparse --depth=1 "file://$temp/remote" "$temp/publisher"
cd "$temp/publisher"
git sparse-checkout set scripts/ci
publish() {
    bash "$scripts/publish-renovate-baselines.sh" "$temp"
}
head_sha() {
    git --git-dir="$temp/remote" rev-parse "refs/heads/$HEAD_REF"
}

publish
[[ "$(head_sha)" == "$HEAD_SHA" ]]
echo invalid > "$temp/$android"
if publish; then echo "Accepted a malformed file" >&2; exit 1; fi
echo 'org:android:2' > "$temp/$android"
touch "$temp/closed"
publish
[[ "$(head_sha)" == "$HEAD_SHA" ]]
rm "$temp/closed"
touch "$temp/close-while-generating"
publish
[[ "$(head_sha)" == "$HEAD_SHA" ]]
rm "$temp/closed" "$temp/close-while-generating"

publish
updated=$(head_sha)
[[ "$updated" != "$HEAD_SHA" && "$(git rev-parse "$updated^")" == "$HEAD_SHA" ]]
[[ "$(git diff --name-only "$HEAD_SHA" "$updated")" == "$android" ]]
[[ "$(git show "$updated:$android")" == org:android:2 ]]
[[ "$(cat scripts/ci/marker)" == main && "$(git show "$updated:scripts/ci/marker")" == branch ]]
echo 'org:ios:2' > "$temp/$ios"
publish
[[ "$(head_sha)" == "$updated" ]]
HEAD_SHA=$updated
publish
updated=$(head_sha)
[[ "$(git rev-parse "$updated^")" == "$HEAD_SHA" ]]
[[ "$(git diff --name-only "$HEAD_SHA" "$updated")" == "$ios" ]]
[[ "$(git show "$updated:$ios")" == org:ios:2 ]]

# A Bazel update has no baselines. Its module lock still has to reach the branch.
HEAD_SHA=$updated
mkdir -p "$temp/hold" "$temp/bazel/android/app"
mv "$temp/app" "$temp/ios-framework" "$temp/hold"
cp "$source_root/MODULE.bazel.lock" "$temp"
publish
updated=$(head_sha)
[[ "$(git diff --name-only "$HEAD_SHA" "$updated")" == MODULE.bazel.lock ]]
HEAD_SHA=$updated
mv "$temp/hold/app" "$temp/hold/ios-framework" "$temp"

# A library update puts a baseline and the Android lock in one commit.
lock=bazel/android/app/maven_lock.json
echo 'org:android:3' > "$temp/$android"
echo '[]' > "$temp/$lock"
if publish; then echo "Accepted an empty Android lock" >&2; exit 1; fi
cp "$source_root/$lock" "$temp/$lock"
echo '{}' > "$temp/MODULE.bazel.lock"
if publish; then echo "Accepted an invalid module lock" >&2; exit 1; fi
rm "$temp/MODULE.bazel.lock"
ln -s "$source_root/MODULE.bazel.lock" "$temp/MODULE.bazel.lock"
if publish; then echo "Accepted a linked module lock" >&2; exit 1; fi
rm "$temp/MODULE.bazel.lock"
[[ "$(head_sha)" == "$HEAD_SHA" ]]
publish
updated=$(head_sha)
[[ "$(git rev-parse "$updated^")" == "$HEAD_SHA" ]]
[[ "$(git diff --name-only "$HEAD_SHA" "$updated")" == "$android"$'\n'"$lock" ]]

# A library of the iOS frameworks also updates the generated module include and its lock.
HEAD_SHA=$updated
cp "$source_root/bazel/generated.MODULE.bazel" "$source_root/bazel/maven_lock.json" "$temp/bazel"
echo '[]' > "$temp/bazel/maven_lock.json"
if publish; then echo "Accepted an invalid iOS lock" >&2; exit 1; fi
cp "$source_root/bazel/maven_lock.json" "$temp/bazel"
echo broken > "$temp/bazel/generated.MODULE.bazel"
if publish; then echo "Accepted an invalid module include" >&2; exit 1; fi
cp "$source_root/bazel/generated.MODULE.bazel" "$temp/bazel"
[[ "$(head_sha)" == "$HEAD_SHA" ]]
publish
updated=$(head_sha)
[[ "$(git diff --name-only "$HEAD_SHA" "$updated")" == $'bazel/generated.MODULE.bazel\nbazel/maven_lock.json' ]]

# Delete the branch after the last head check. A normal push would recreate it.
HEAD_SHA=$updated
git --git-dir="$temp/remote" update-ref refs/heads/backup "$HEAD_SHA"
echo 'org:android:4' > "$temp/$android"
export REAL_GIT
REAL_GIT=$(command -v git)
cat > "$temp/git" <<'EOF'
#!/usr/bin/env bash
set -eu
if [[ "$1" == push ]]; then
    if [[ -f "$RUNNER_TEMP/denied" ]]; then exit 17; fi
    "$REAL_GIT" --git-dir="$RUNNER_TEMP/remote" update-ref -d "refs/heads/$HEAD_REF"
fi
exec "$REAL_GIT" "$@"
EOF
chmod +x "$temp/git"
touch "$temp/denied"
status=0
publish || status=$?
[[ "$status" == 17 && "$(head_sha)" == "$HEAD_SHA" ]]
rm "$temp/denied"
publish
[[ -z "$(git ls-remote origin "refs/heads/$HEAD_REF")" ]]
echo "Renovate baseline checks passed for Android, iOS, the Bazel locks, unchanged, malformed, closed, stale and deleted branches"
