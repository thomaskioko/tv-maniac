#!/usr/bin/env python3
"""Prepare CI and nightly job times for the metrics site."""
import argparse
import json
import os
import subprocess
from datetime import datetime
from pathlib import Path

SNAPSHOT_JOB = "bazel-ios-snapshot-test"
DOWNLOAD_PRODUCTS = "Download the build products"
BUNDLE_WAIT = "Wait for the snapshot test bundle"


def executions(attempts):
    # A partial rerun can list a finished job again with a new ID but its original start and end.
    first = {}
    for row in attempts:
        key = (row["runId"], row["startedAt"], row["completedAt"], row["conclusion"])
        if key not in first or row["attempt"] < first[key]["attempt"]:
            first[key] = row
    return list(first.values())


def bundle_wait(steps):
    for step in steps:
        if step["name"].endswith(BUNDLE_WAIT):
            start, end = step.get("started_at"), step.get("completed_at")
            if step["conclusion"] == "success" and start and end:
                return (datetime.fromisoformat(end.replace("Z", "+00:00"))
                        - datetime.fromisoformat(start.replace("Z", "+00:00"))).total_seconds()
            return None
    # Older jobs ran snapshots without a separate wait. An incomplete list tells us nothing.
    if any(step["name"].endswith("Run Snapshot Tests") and step["conclusion"] == "success" for step in steps):
        return 0


def step_measurement(row, api, cache, name, measure):
    run, attempt = row["runId"], row["attempt"]
    path = cache / f"{run}-{attempt}.json"
    if path.exists():
        return json.loads(path.read_text())
    page = 1
    while True:
        try:
            result = api(f"runs/{run}/attempts/{attempt}/jobs?per_page=100&page={page}")
        except subprocess.CalledProcessError:
            return None
        for job in result["jobs"]:
            if (job["name"] == name and job["head_sha"] == row["headSha"]
                    and job["conclusion"] == "success"):
                value = measure(job.get("steps") or [])
                if value is not None:
                    cache.mkdir(parents=True, exist_ok=True)
                    path.write_text(json.dumps(value))
                return value
        if not result["jobs"] or page * 100 >= result["total_count"]:
            return None
        page += 1


def wait_seconds(row, api, cache):
    def measure(steps):
        wait = bundle_wait(steps)
        return wait if wait is not None and 0 <= wait <= row["durationSeconds"] else None

    return step_measurement(row, api, cache, SNAPSHOT_JOB, measure)


def uses_build_products(steps):
    names = [step["name"] for step in steps if step["conclusion"] == "success"]
    built = any(name.endswith("Build iOS App") for name in names)
    downloaded = any(name.endswith(DOWNLOAD_PRODUCTS) for name in names)
    return downloaded if built != downloaded else None


def additional_build_seconds(row, builds, api, cache):
    reused = step_measurement(row, api, cache / "ui-products", "ios-ui-test", uses_build_products)
    if reused is None:
        return None
    if not reused:
        return 0
    # A retry of only the tests can reuse the last build of this workflow run.
    candidates = [build for build in builds if build["runId"] == row["runId"]
                  and build["headSha"] == row["headSha"] and build["attempt"] <= row["attempt"]]
    build = max(candidates, key=lambda candidate: candidate["attempt"], default=None)
    if build and build["conclusion"] == "success":
        return build["durationSeconds"]


def collect(jobs, api, cache):
    passed = set()
    pushes = []
    builds = []
    tests = []
    for job in jobs:
        job["attempts"] = executions(job["attempts"])
        name = job["name"].split(" / ", 1)[-1]
        if job["name"] == "Nightly / build-ios":
            builds.extend(job["attempts"])
        for row in job["attempts"]:
            if row.get("headBranch") != "main" or row["conclusion"] != "success" or not row.get("headSha"):
                continue
            if name == "ios-snapshot-test" and row["event"] in ("push", "schedule", "workflow_dispatch"):
                passed.add(row["headSha"])
            if name == SNAPSHOT_JOB and row["event"] == "push":
                pushes.append(row)
            if job["name"] == "Nightly / ios-ui-test" and row["event"] in ("schedule", "workflow_dispatch"):
                tests.append(row)

    for row in tests:
        row["additionalBuildSeconds"] = additional_build_seconds(row, builds, api, cache)
        if row["additionalBuildSeconds"] is None:
            print(f"::warning::Unknown UI build time for run {row['runId']} attempt {row['attempt']}")

    for row in pushes:
        if row["headSha"] in passed:
            row["bundleWaitSeconds"] = wait_seconds(row, api, cache)
            if row["bundleWaitSeconds"] is None:
                print(f"::warning::No snapshot wait measurement for run {row['runId']} attempt {row['attempt']}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("data", type=Path)
    parser.add_argument("--repo", default=os.environ.get("GITHUB_REPOSITORY", "thomas-kioko/tv-maniac"))
    parser.add_argument("--cache", type=Path, default=Path(".metrics-cache/snapshot-waits"))
    args = parser.parse_args()

    def api(path):
        return json.loads(subprocess.check_output(["gh", "api", f"repos/{args.repo}/actions/{path}"]))

    paths = [args.data / "ci.json", args.data / "nightly.json"]
    files = {path: json.loads(path.read_text()) for path in paths}
    collect([job for data in files.values() for job in data["jobs"]], api, args.cache)
    releases = args.data / "releases.json"
    if releases.exists():
        files[releases] = json.loads(releases.read_text())
        for job in files[releases]["jobs"]:
            job["attempts"] = executions(job["attempts"])
    for path, data in files.items():
        path.write_text(json.dumps(data, indent=4, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
