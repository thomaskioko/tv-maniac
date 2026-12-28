#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")" && pwd)/check-bazel-pins-artifact.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail=0

archive() {
  rm -rf "$work/artifact"; mkdir "$work/artifact"
  python3 - "$work/artifact/bazel-pins.tar" "$@" <<'PY'
import io
import sys
import tarfile

with tarfile.open(sys.argv[1], "w") as archive:
    for entry in sys.argv[2:]:
        kind, _, name = entry.partition(":")
        info = tarfile.TarInfo(name)
        if kind == "file":
            info.size = 1
            archive.addfile(info, io.BytesIO(b"x"))
        elif kind == "dir":
            info.type = tarfile.DIRTYPE
            archive.addfile(info)
        else:
            info.type = tarfile.SYMTYPE
            info.linkname = "../../../etc/passwd"
            archive.addfile(info)
PY
}

expect() {
  local name=$1 want=$2 want_message=$3
  shift 3
  archive "$@"
  bash "$script" "$work/artifact" > "$work/out.txt" 2>&1
  local code=$?
  if [ "$code" = "$want" ] && { [ -z "$want_message" ] || grep -qF -- "$want_message" "$work/out.txt"; }; then
    echo "PASS $name"
  else
    echo "FAIL $name -> exit $code, want $want and '$want_message': $(tr '\n' ' ' < "$work/out.txt")"
    fail=1
  fi
}

expect "accepts the pins and the Sentry include" 0 "" file:bazel/spm/Package.resolved file:bazel/spm/Package.swift file:bazel/spm/sentry.MODULE.bazel
expect "accepts the lockfile with the pins" 0 "" file:bazel/spm/Package.resolved file:MODULE.bazel.lock
expect "accepts the Maven pins and the generated module include" 0 "" file:bazel/generated.MODULE.bazel file:bazel/maven_lock.json file:MODULE.bazel.lock
expect "refuses another generated file of bazel" 1 "refused: bazel/rules/plugins/options.bzl" file:bazel/maven_lock.json file:bazel/rules/plugins/options.bzl
expect "refuses a BUILD file next to the Maven pins" 1 "refused: core/logger/implementation/BUILD.bazel" file:bazel/generated.MODULE.bazel file:core/logger/implementation/BUILD.bazel
expect "refuses MODULE.bazel" 1 "refused: MODULE.bazel" file:MODULE.bazel.lock file:MODULE.bazel
expect "refuses another file of the root" 1 "refused: README.md" file:MODULE.bazel.lock file:README.md
expect "refuses a file outside bazel/spm" 1 "ios/Packages/Home/Package.swift" file:bazel/spm/Package.resolved file:ios/Packages/Home/Package.swift
expect "refuses a file of bazel/spm that is not a pin" 1 "bazel/spm/BUILD.bazel" file:bazel/spm/BUILD.bazel
expect "refuses a folder that only starts like bazel/spm" 1 "bazel/spm-other/Package.swift" file:bazel/spm-other/Package.swift
expect "refuses a file in a folder of bazel/spm" 1 "bazel/spm/.build/Package.swift" file:bazel/spm/.build/Package.swift
expect "refuses a path that climbs out of bazel/spm" 1 "bazel/spm/../../ios/Package.swift" file:bazel/spm/../../ios/Package.swift
expect "refuses an absolute path" 1 "/etc/Package.swift" file:/etc/Package.swift
expect "refuses a link in bazel/spm" 1 "not a regular file" link:bazel/spm/Package.resolved
expect "refuses a folder entry" 1 "bazel/spm/sub/" dir:bazel/spm/sub
expect "refuses an archive with no file" 1 "holds no file"

archive file:bazel/spm/Package.resolved
echo x > "$work/artifact/scripts-ci-check-bazel-pins-artifact.sh"
bash "$script" "$work/artifact" > "$work/out.txt" 2>&1
if [ $? = 1 ] && grep -q "scripts-ci-check-bazel-pins-artifact.sh" "$work/out.txt"; then echo "PASS refuses a file next to the archive"; else echo "FAIL file next to the archive: $(cat "$work/out.txt")"; fail=1; fi

archive file:bazel/spm/Package.resolved
mkdir "$work/artifact/scripts"
bash "$script" "$work/artifact" > "$work/out.txt" 2>&1
if [ $? = 1 ] && grep -q "scripts" "$work/out.txt"; then echo "PASS refuses a folder next to the archive"; else echo "FAIL folder next to the archive: $(cat "$work/out.txt")"; fail=1; fi

archive file:bazel/spm/Package.resolved
mv "$work/artifact/bazel-pins.tar" "$work/artifact/other.tar"
bash "$script" "$work/artifact" > "$work/out.txt" 2>&1
if [ $? = 1 ]; then echo "PASS refuses an archive of another name"; else echo "FAIL other name: $(cat "$work/out.txt")"; fail=1; fi

archive file:bazel/spm/Package.resolved
mv "$work/artifact/bazel-pins.tar" "$work/real.tar"
ln -s "$work/real.tar" "$work/artifact/bazel-pins.tar"
bash "$script" "$work/artifact" > "$work/out.txt" 2>&1
if [ $? = 1 ]; then echo "PASS refuses a link in place of the archive"; else echo "FAIL link archive: $(cat "$work/out.txt")"; fail=1; fi

rm -rf "$work/artifact"; mkdir "$work/artifact"
bash "$script" "$work/artifact" > "$work/out.txt" 2>&1
if [ $? = 1 ]; then echo "PASS refuses an empty folder"; else echo "FAIL empty folder: $(cat "$work/out.txt")"; fail=1; fi

bash "$script" "$work/missing" > "$work/out.txt" 2>&1
if [ $? = 1 ] && grep -q "Usage" "$work/out.txt"; then echo "PASS refuses a missing folder"; else echo "FAIL missing archive: $(cat "$work/out.txt")"; fail=1; fi
bash "$script" > "$work/out.txt" 2>&1
if [ $? = 1 ] && grep -q "Usage" "$work/out.txt"; then echo "PASS refuses no argument"; else echo "FAIL no argument: $(cat "$work/out.txt")"; fail=1; fi

android_lock() {
  local expected=$1 description=$2
  local actual=reject
  if bash "$script" "$work/android" android > "$work/out.txt" 2>&1; then actual=accept; fi
  if [[ "$actual" == "$expected" ]]; then
    echo "PASS $description"
  else
    echo "FAIL $description (expected $expected, got $actual)"
    fail=1
  fi
}

mkdir "$work/android"
lock="$work/android/maven_lock.json"
source_lock="$(dirname "$script")/../../bazel/android/app/maven_lock.json"
cp "$source_lock" "$lock"
android_lock accept "accept the Android app lock"
touch "$work/android/extra"
android_lock reject "reject an extra file next to the Android lock"
rm "$work/android/extra" "$lock"
ln -s "$source_lock" "$lock"
android_lock reject "reject a link to the Android lock"
rm "$lock"
android_lock reject "reject a missing Android lock"
printf '%s\n' '[]' > "$lock"
android_lock reject "reject an empty dependency list"
jq '.[0].sha256 = "invalid"' "$source_lock" > "$lock"
android_lock reject "reject an invalid checksum"
cat "$source_lock" "$source_lock" > "$lock"
android_lock reject "reject a second JSON document"
expect "reject the Android lock in the shared pins" 1 "refused: bazel/android/app/maven_lock.json" file:bazel/android/app/maven_lock.json

exit $fail
