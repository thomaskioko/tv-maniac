#!/usr/bin/env bash
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/gradle.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
export GITHUB_STEP_SUMMARY="$work/summary"
cat > gradlew <<'EOF'
#!/usr/bin/env bash
set -eu
test "$1" = --console=plain
test "$2" = :app:assembleRelease
test "$3" = "value with spaces"
echo 'private console details' >&2
echo "${COUNTS:-123 actionable tasks: 80 executed, 31 from cache, 12 up-to-date}"
exit "${RESULT:-0}"
EOF
chmod +x gradlew

bash "$script" :app:assembleRelease "value with spaces" > log
grep -q 'private console details' log
grep -q '123 total, 31 from cache, 12 up to date' summary
grep -q 'status 0' summary
if grep -q 'private' summary; then exit 1; fi

result=0
RESULT=17 bash "$script" :app:assembleRelease "value with spaces" > log || result=$?
test "$result" = 17
grep -q 'status 17' summary

COUNTS='0 actionable tasks: 0 executed' bash "$script" :app:assembleRelease "value with spaces" > log
grep -q '0 total, 0 from cache, 0 up to date' summary
export GITHUB_STEP_SUMMARY="$work/missing/summary"
for expected in 0 44; do
  result=0
  RESULT=$expected bash "$script" :app:assembleRelease "value with spaces" > log 2>&1 || result=$?
  test "$result" = "$expected"
done

# Exercise the release command through the same wrapper, without a keystore.
export GITHUB_STEP_SUMMARY="$work/summary"
mkdir -p scripts/ci app/build/outputs/{apk/release,bundle/release,mapping/release}
cp "$script" scripts/ci/
cp "$(dirname "$script")/build-android-release.sh" scripts/ci/
cat > gradlew <<'EOF'
#!/usr/bin/env bash
set -eu
test "$ORG_GRADLE_PROJECT_releaseStorePassword" = fixture-store
test "$ORG_GRADLE_PROJECT_releaseKeyPassword" = fixture-key
[[ "$*" != *fixture-* ]]
test "$2" = :app:bundleRelease
test "$3" = :app:assembleRelease
[[ " $* " == *" -Papp.versionSuffix=$SUFFIX "* ]]
EOF
export SIGNING_STORE_PASSWORD=fixture-store SIGNING_KEY_PASSWORD=fixture-key
outputs=app/build/outputs
echo mapping > "$outputs/mapping/release/mapping.txt"
zip -q "$outputs/apk/release/app-release.apk" gradlew
cp "$outputs/apk/release/app-release.apk" "$outputs/bundle/release/app-release.aab"
for channel in dev beta release; do
  suffix="-$channel"
  if [[ "$channel" = release ]]; then suffix=""; fi
  SUFFIX="$suffix" bash scripts/ci/build-android-release.sh "$channel" > log
done
echo corrupt > "$outputs/bundle/release/app-release.aab"
if SUFFIX=-dev bash scripts/ci/build-android-release.sh dev > log 2>&1; then
  echo "Accepted a corrupt app bundle" >&2
  exit 1
fi
