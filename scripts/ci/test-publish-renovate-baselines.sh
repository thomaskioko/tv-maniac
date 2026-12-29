#!/usr/bin/env bash
# Exercise the publish step against a local remote with the same sparse checkout as CI.
set -euo pipefail
scripts=$(cd "$(dirname "$0")" && pwd)
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
export RUNNER_TEMP="$temp" GITHUB_REPOSITORY=org/app GITHUB_REPOSITORY_OWNER=org HEAD_REF=renovate/work
export PATH="$temp:$PATH"
cat > "$temp/gh" <<'EOF'
#!/usr/bin/env bash
set -eu
[[ "$1" == api ]]
if [[ -f "$RUNNER_TEMP/closed" ]]; then
    echo '[]'
else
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
mkdir -p app/dependencies ios-framework/dependencies scripts/ci
echo 'org:android:1' > "$android"
echo 'org:ios:1' > "$ios"
echo main > scripts/ci/marker
git add "$android" "$ios" scripts/ci/marker
git -c user.name=test -c user.email=test@example.org commit -qm main
git push -q origin main
git switch -qc "$HEAD_REF"
echo branch > scripts/ci/marker
git -c user.name=test -c user.email=test@example.org commit -qam branch
git push -q origin "$HEAD_REF"
HEAD_SHA=$(git rev-parse HEAD)
export HEAD_SHA
cp -R app ios-framework "$temp"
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

publish
updated=$(head_sha)
[[ "$updated" != "$HEAD_SHA" && "$(git rev-parse "$updated^")" == "$HEAD_SHA" ]]
[[ "$(git diff --name-only "$HEAD_SHA" "$updated")" == "$android" ]]
[[ "$(git show "$updated:$android")" == org:android:2 ]]
[[ "$(cat scripts/ci/marker)" == main && "$(git show "$updated:scripts/ci/marker")" == branch ]]
echo 'org:ios:2' > "$temp/$ios"
publish
[[ "$(head_sha)" == "$updated" ]]
echo "Renovate baselines passed unchanged, malformed, closed, changed and stale PR checks"
