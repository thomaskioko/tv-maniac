#!/usr/bin/env bash
set -euo pipefail

data="${1:-build/metrics-site/data}"
site="${2:-build/site}"

mkdir -p "$site/data"
cp -R site/. "$site/"
cp "$data"/*.json "$site/data/"

for file in index.html android-size.html ios-size.html ci.html releases.html nightly.html bazel.html build-times.html build-benchmarks.html benchmarks.html metric.html assets/app.js assets/series.js assets/models.js assets/style.css \
  data/overview.json data/size.json data/benchmarks.json data/build-times.json data/ci.json data/releases.json data/nightly.json data/scheduled-runs.json data/baseline-profiles.json; do
  if [ ! -s "$site/$file" ]; then
    echo "::error title=Site incomplete::$site/$file is missing or empty, not deploying."
    exit 1
  fi
done
echo "Assembled the site in $site"
