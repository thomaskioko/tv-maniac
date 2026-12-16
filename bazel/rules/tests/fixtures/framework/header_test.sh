#!/bin/sh
set -eu

header=""
for file in "$@"; do
    case "$file" in
        */Headers/*.h) header="$file" ;;
    esac
done
[ -n "$header" ] || { echo "no header among: $*" >&2; exit 1; }

for swift_name in "$OWN_SWIFT_NAME" "$EXPORTED_SWIFT_NAME"; do
    grep -q "swift_name(\"$swift_name\")" "$header" || { echo "$header has no Swift name $swift_name" >&2; exit 1; }
done
