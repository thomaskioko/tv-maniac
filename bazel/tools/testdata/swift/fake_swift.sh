#!/bin/bash
set -euo pipefail
if [ "$1 $2" = "package dump-package" ]; then
  model="$FAKE_SWIFT_MODELS/$(basename "$4").json"
  if [ ! -f "$model" ]; then echo "error: the manifest of $(basename "$4") does not compile" >&2; exit 1; fi
  cat "$model"
elif [ "$1 $2" = "package resolve" ]; then
  if [ -n "${FAKE_SWIFT_RESOLVE_FAILS:-}" ]; then echo "error: could not resolve the dependencies" >&2; exit 1; fi
  mkdir -p "$4/.build/checkouts/sentry-cocoa"
  cp "$FAKE_SWIFT_RESOLVED" "$4/Package.resolved"
  cp "$FAKE_SWIFT_SENTRY_MANIFEST" "$4/.build/checkouts/sentry-cocoa/Package.swift"
else
  echo "unexpected: $*" >&2
  exit 2
fi
