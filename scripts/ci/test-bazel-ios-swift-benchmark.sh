#!/usr/bin/env bash
# Mutations must edit only their designated tracked source and be reversible.
set -euo pipefail
script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
repo=$(git rev-parse --show-toplevel)
tmp=$(mktemp -d)
trap 'chmod -R u+w "$tmp"; rm -rf "$tmp"' EXIT
git -C "$repo" archive HEAD ios/Packages/Settings/Sources/Settings/SettingsView.swift \
    ios/Packages/Components/Sources/Components/BadgeChip.swift \
    ios/Packages/CoreKit/Sources/CoreKit/CoreLogger.swift \
    data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager.kt | tar -x -C "$tmp"
cd "$tmp"
git init -q
git add .
git -c user.name=Fixture -c user.email=fixture@example.com commit -qm fixture
for scenario in warm swift-settings swift-components swift-core kotlin-private kotlin-api; do
    path=$(bash "$script_dir/bazel-ios-swift-benchmark.sh" mutate "$scenario")
    [[ "$(git diff --name-only)" == "$path" ]]
    if [[ "$scenario" == warm ]]; then [[ -z "$path" ]]; else
        [[ -n "$path" ]]
        git restore -- "$path"
    fi
    git diff --quiet
done
mkdir -p "$tmp/bin" "$tmp/run/bazel-benchmark-output/generated"
printf '#!/bin/sh\n' > "$tmp/bin/bazel"
touch "$tmp/run/bazel-benchmark-output/generated/file"
chmod +x "$tmp/bin/bazel"
chmod a-w "$tmp/run/bazel-benchmark-output/generated"
PATH="$tmp/bin:$PATH" bash "$script_dir/bazel-ios-swift-benchmark.sh" cleanup "$tmp/run"
[[ ! -e "$tmp/run/bazel-benchmark-output" ]]
echo "Swift benchmark mutation and cleanup checks passed"
