#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
version="$(sed -nE 's/^app-gradle-plugins = "([^"]+)"$/\1/p' "$root/gradle/libs.versions.toml")"
[ -n "$version" ] || { echo "error: no app-gradle-plugins version in gradle/libs.versions.toml" >&2; exit 1; }

path="io/github/thomaskioko/gradle/plugins/launcher/$version/launcher-$version-all.jar"
if grep -qx 'use.maven.local=true' "$root/gradle.properties"; then
  jar="$HOME/.m2/repository/$path"
  [ -f "$jar" ] || { echo "error: $jar does not exist. Run publishLocal for version $version in app-gradle-plugins first." >&2; exit 1; }
else
  jar="$root/build/launcher/launcher-$version-all.jar"
  if [ ! -f "$jar" ]; then
    mkdir -p "$(dirname "$jar")"
    partial="$(mktemp "$jar.XXXXXX")"
    trap 'rm -f "$partial"' EXIT
    curl -fsSL -o "$partial" "https://repo1.maven.org/maven2/$path" \
      || { echo "error: could not download launcher $version from Maven Central" >&2; exit 1; }
    mv "$partial" "$jar"
  fi
fi

exec java -jar "$jar" "$@"
