#!/usr/bin/env bash
# Run after ./gradlew graphUpdate to check generated README files.
# The optional patch argument provides a way to recover the generated changes.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
patch=${1:-}
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT
# Compare against HEAD without staging files in the developer's real index.
export GIT_INDEX_FILE="$scratch/index"
git read-tree HEAD
git add -- '**/README.md'
if git diff --cached --quiet --exit-code -- '**/README.md'; then
    exit 0
fi
git diff --cached --stat -- '**/README.md'
if [[ -n "$patch" ]]; then
    git diff --cached --binary -- '**/README.md' > "$patch"
fi
echo "::error::Module graphs are stale. Run ./gradlew graphUpdate and commit the updated README.md files."
exit 1
