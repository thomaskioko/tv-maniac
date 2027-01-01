#!/usr/bin/env bash
set -uo pipefail
script="$(cd "$(dirname "$0")/.." && pwd)/run.sh"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
mkdir -p "$work/repo/scripts" "$work/repo/gradle" "$work/bin" "$work/home"
cp "$script" "$work/repo/scripts/"
echo 'app-gradle-plugins = "1.2.3"' > "$work/repo/gradle/libs.versions.toml"
echo 'use.maven.local=false' > "$work/repo/gradle.properties"
cat > "$work/bin/curl" <<'STUB'
#!/usr/bin/env bash
while [ $# -gt 1 ]; do [ "$1" = -o ] && output="$2"; shift; done
echo "$1" >> "$CALLS"
echo partial > "$output"
exit "${CURL_EXIT:-0}"
STUB
cat > "$work/bin/java" <<'STUB'
#!/usr/bin/env bash
[ -f "$2" ] || exit 99
printf '<%s>' "$@"
exit "${JAVA_EXIT:-0}"
STUB
chmod +x "$work/bin/curl" "$work/bin/java"
export CALLS="$work/calls" HOME="$work/home" PATH="$work/bin:$PATH"
path=io/github/thomaskioko/gradle/plugins/launcher/1.2.3/launcher-1.2.3-all.jar
jar="$work/repo/build/launcher/launcher-1.2.3-all.jar"
fail=0

check() {
  if [ "$2" = "$3" ]; then echo "PASS $1"; else echo "FAIL $1: expected '$3', got '$2'"; fail=1; fi
}
run() { output=$(bash "$work/repo/scripts/run.sh" "$@" 2>&1); code=$?; }

CURL_EXIT=22 run --help
check "failed download" "$code $output" "1 error: could not download launcher 1.2.3 from Maven Central"
check "no jar after a failed download" "$(ls "$work/repo/build/launcher")" ""

: > "$CALLS"
run --flag "first flag=true" --device booted
check "arguments" "$code $output" "0 <-jar><$jar><--flag><first flag=true><--device><booted>"
JAVA_EXIT=3 run --help
check "exit code" "$code" 3
check "one download" "$(cat "$CALLS")" "https://repo1.maven.org/maven2/$path"

: > "$CALLS"
echo 'use.maven.local=true' > "$work/repo/gradle.properties"
run --help
check "no local jar" "$code $output" "1 error: $HOME/.m2/repository/$path does not exist. Run publishLocal for version 1.2.3 in app-gradle-plugins first."
mkdir -p "$HOME/.m2/repository/$(dirname "$path")"; touch "$HOME/.m2/repository/$path"
run --help
check "local jar" "$code $output" "0 <-jar><$HOME/.m2/repository/$path><--help>"
check "no download for a local jar" "$(cat "$CALLS")" ""

echo 'other = "1.2.3"' > "$work/repo/gradle/libs.versions.toml"
run --help
check "no version" "$code $output" "1 error: no app-gradle-plugins version in gradle/libs.versions.toml"
exit "$fail"
