#!/usr/bin/env bash
set -euo pipefail

gh workflow run metrics-site.yml --ref main
