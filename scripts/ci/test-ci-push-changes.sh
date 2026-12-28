#!/usr/bin/env bash
set -euo pipefail
script="$(cd "$(dirname "$0")" && pwd)/ci-push-changes.sh"; repo=$(mktemp -d); trap 'rm -rf "$repo"' EXIT; cd "$repo" || exit 1

commit() {
  mkdir -p "$(dirname "$1")"
  echo "$RANDOM" >> "$1"
  git add -- "$1"
  git commit -qm "$1"
}

expect() {
  local name=$1 enabled=$2 base=$3 key want="snapshot-test=true bazel-ios=true " got
  for key in bazel-scripts bazel-benchmark bazel-metrics bazel-build-files bazel-config bazel-xcode bazel-android; do
    if [[ " $enabled " == *" $key "* ]]; then
      want+="$key=true "
    else
      want+="$key=false "
    fi
  done
  got="$(bash "$script" "$base" | tr '\n' ' ')"
  if [ "$got" != "$want" ]; then
    echo "FAIL $name: want '$want', got '$got'"
    exit 1
  fi
  echo "PASS $name"
}

git init -q
git config commit.gpgsign false
git config user.name Fixture
git config user.email fixture@example.com
commit README.md
start=$(git rev-parse HEAD)
commit scripts/ci/write-bazel-xcode-config.sh
rules=$(git rev-parse HEAD)
commit data/shows/api/src/Foo.kt

expect "keeps app checks without test suites for a source push" "" "$rules"
expect "checks the Xcode script from an earlier commit in the push" "bazel-xcode" "$start"

sources=$(git rev-parse HEAD)
commit bazel/tools/generate_build_files.py
expect "checks module resolution for a generator change" "bazel-build-files bazel-config" "$sources"

tools=$(git rev-parse HEAD)
commit scripts/ci/test-check-bazel-pins-artifact.sh
commit scripts/metrics/test_append.py
commit scripts/ci/bazel-ios-benchmark.sh
expect "tests scripts and metrics changed across the push" "bazel-scripts bazel-benchmark bazel-metrics" "$tools"

android=$(git rev-parse HEAD)
commit benchmark/BUILD.bazel
commit README.md
expect "checks the benchmark from an earlier commit in the push" "bazel-android" "$android"

commit core/shows/src/commonMain/kotlin/Show.kt
expect "checks added source directories" "bazel-build-files" HEAD^
commit core/shows/src/commonMain/kotlin/Show.kt
expect "skips generation after an ordinary edit" "" HEAD^
git mv core/shows/src/commonMain/kotlin/Show.kt Show.kt
git commit -qm "Move the source out of the module"
commit README.md
expect "checks a removed directory across a multi-commit push" "bazel-build-files" HEAD~2

all_tests="bazel-scripts bazel-benchmark bazel-metrics bazel-build-files bazel-config bazel-xcode bazel-android"
commit .github/workflows/ci.yml
expect "runs all suites when CI changes" "$all_tests" HEAD^
expect "runs all suites when the old commit is missing" "$all_tests" 0000000000000000000000000000000000000000
expect "runs all suites for a push with no old commit" "$all_tests" ""
