#!/bin/bash
# The change checks of the ci.yml jobs build-changes and ios-snapshot-changes. On a pull request,
# build-ios runs unless only Android, docs/ or Markdown files changed, and the snapshot tests run
# only when a file under ios/ changed (Markdown excepted). On other events, both run.
set -eu

if [ "$EVENT_NAME" != "pull_request" ]; then
  echo "run-build-ios=true" >> "$GITHUB_OUTPUT"
  echo "run-snapshot-test=true" >> "$GITHUB_OUTPUT"
  exit 0
fi

files="$(git diff --name-only --no-renames HEAD^1 HEAD)"

if grep -qvE '\.md$|^docs/|^app/|^features/[^/]+/ui/|^android-designsystem/|^benchmark/' <<< "$files"; then
  echo "run-build-ios=true" >> "$GITHUB_OUTPUT"
else
  echo "run-build-ios=false" >> "$GITHUB_OUTPUT"
fi

if grep -vE '\.md$' <<< "$files" | grep -q '^ios/'; then
  echo "run-snapshot-test=true" >> "$GITHUB_OUTPUT"
else
  echo "run-snapshot-test=false" >> "$GITHUB_OUTPUT"
fi
