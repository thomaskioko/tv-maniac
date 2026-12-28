#!/usr/bin/env python3
"""Read weekly step times from Actions. Use --run to preview a branch trial locally."""
import argparse
import json
import os
import subprocess
from datetime import datetime, timezone
from pathlib import Path

JOBS = {
    "Generate Baseline Profiles": ("profiles", "gradle"),
    "baseline-profiles": ("profiles", "gradle"),
    "bazel-baseline-profiles": ("profiles", "bazel"),
    "baseline-profile-benchmark-apk": ("benchmarkApk", "gradle"),
    "bazel-baseline-profile-benchmark-apk": ("benchmarkApk", "bazel"),
    "baseline-profile-apks": ("bothApks", "gradle"),
    "bazel-baseline-profile-apks": ("bothApks", "bazel"),
}
GENERATE = "Generate Baseline Profile"
CHECK = "Check the profile size"
PUBLISH = "Open a pull request with the new profile"
MERGE = "Merge the pull request when its checks pass"
METRICS = ("apkBytes", "appBytes", "baselineRules", "startupRules", "missingRules", "extraRules",
           "cacheHits", "actionCacheHits", "actions", "criticalPathSeconds", "analysisSeconds", "executionSeconds",
           "gradleTasks", "gradleFromCache")


def elapsed(start, end):
    if start and end:
        seconds = (datetime.fromisoformat(end.replace("Z", "+00:00"))
                   - datetime.fromisoformat(start.replace("Z", "+00:00"))).total_seconds()
        if seconds >= 0:
            return seconds


def measure(job):
    scope, tool = JOBS[job["name"]]
    steps = {step["name"]: step for step in job.get("steps") or []}
    build = "Build benchmark APK" if scope == "benchmarkApk" else "Build app and benchmark"

    def duration(name):
        step = steps.get(name, {})
        if step.get("conclusion") == "success":
            return elapsed(step.get("started_at"), step.get("completed_at"))

    # An error opening the pull request after validation does not invalidate generation.
    checked = scope == "profiles" and all(duration(name) is not None for name in (build, GENERATE, CHECK))
    return {
        "repeatSeconds": duration("Repeat app and benchmark build"),
        "installMetadataSeconds": duration("Prepare Gradle installation metadata"),
        "scope": scope, "tool": tool, "headSha": job["head_sha"],
        "jobId": job["id"], "url": job["html_url"], "labels": sorted(job["labels"]),
        "date": (job["started_at"] or job["created_at"])[:10],
        "status": job["conclusion"] or job["status"],
        "buildSeconds": duration(build),
        "restoreSeconds": duration("Restore the benchmark build cache"),
        "saveSeconds": duration("Save verified benchmark outputs"),
        "generationSeconds": duration(GENERATE),
        "throughCheckSeconds": elapsed(steps[build]["started_at"], steps[CHECK]["completed_at"]) if checked else None,
        "jobSeconds": elapsed(job["started_at"], job["completed_at"]),
        "queuedSeconds": elapsed(job["created_at"], job["started_at"]),
        "profileCheck": steps.get(CHECK, {}).get("conclusion"),
        "openPr": steps.get(PUBLISH, {}).get("conclusion"),
        "mergePr": steps.get(MERGE, {}).get("conclusion"),
        "failedStep": next((name for name, step in steps.items() if step.get("conclusion") == "failure"), None),
    }


def attempt_jobs(api, cache, run_id, attempt):
    path = cache / f"{run_id}-{attempt}.json"
    if path.exists():
        return json.loads(path.read_text())
    jobs = []
    page = 1
    while True:
        response = api(f"runs/{run_id}/attempts/{attempt}/jobs?per_page=100&page={page}")
        jobs.extend(response["jobs"])
        if len(jobs) >= response["total_count"] or not response["jobs"]:
            break
        page += 1
    rows = [measure(job) for job in jobs if job["name"] in JOBS and job["conclusion"] != "skipped"]
    for row in rows:
        if row["scope"] == "benchmarkApk" and row["restoreSeconds"] is not None:
            name = f"Prepare the {row['tool']} benchmark cache"
            seed = next((job for job in jobs if job["name"] == name and job["head_sha"] == row["headSha"]), None)
            if seed and seed["conclusion"] == "success":
                row["seedJobSeconds"] = elapsed(seed["started_at"], seed["completed_at"])
                save = next((step for step in seed["steps"] if step["name"] == "Save the benchmark build cache"), {})
                row["saveSeconds"] = elapsed(save.get("started_at"), save.get("completed_at"))
    if rows and all(job["status"] == "completed" for job in jobs):
        cache.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(rows))
    return rows


def selected_runs(jobs):
    # The Gradle workflow group can include several jobs and only the latest retry.
    runs = {}
    for job in jobs["jobs"]:
        for row in job["attempts"]:
            if row["headBranch"] != "main" or row["event"] not in ("schedule", "workflow_dispatch"):
                continue
            run_id = row["runId"]
            if run_id not in runs or row["attempt"] > runs[run_id]["attempt"]:
                runs[run_id] = row
    return runs.values()


def collect(api, runs, cache, records):
    by_key = {}
    for record in records:
        data = record["metadata"]
        key = (int(data["runId"]), int(data["attempt"]), data["scope"], data["tool"], record["commit"])
        by_key[key] = record

    results = []
    for run in runs:
        run_id = run["runId"]
        for attempt in range(1, run["attempt"] + 1):
            for row in attempt_jobs(api, cache, run_id, attempt):
                key = (run_id, attempt, row["scope"], row["tool"], row["headSha"])
                record = by_key.get(key, {})
                results.append({
                    **row, "runId": run_id, "attempt": attempt, "branch": run["headBranch"], "event": run["event"],
                    "inputs": record.get("metadata", {}).get("inputs") or {},
                    "values": {name: value for name, value in record.get("values", {}).items() if name in METRICS},
                })
    return {"generated": datetime.now(timezone.utc).isoformat(), "jobs": results}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("--repo", default=os.environ.get("GITHUB_REPOSITORY", "thomas-kioko/tv-maniac"))
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--jobs", type=Path, help="Gradle workflow group JSON")
    source.add_argument("--run", action="append", type=int, help="include every attempt of a specific run")
    parser.add_argument("--cache", type=Path, default=Path(".metrics-cache/baseline-profiles"))
    parser.add_argument("--metadata", type=Path, default=Path("build/metrics-branch/performance/baseline-profile-builds.json"))
    args = parser.parse_args()

    def api(path):
        return json.loads(subprocess.check_output(["gh", "api", f"repos/{args.repo}/actions/{path}"]))

    if args.run:
        runs = []
        for run_id in dict.fromkeys(args.run):
            run = api(f"runs/{run_id}")
            if run["path"].split("@")[0] != ".github/workflows/baseline-profile.yml":
                parser.error(f"Run {run_id} belongs to a different workflow")
            runs.append({"runId": run_id, "attempt": run["run_attempt"], "headBranch": run["head_branch"], "event": run["event"]})
    else:
        runs = selected_runs(json.loads(args.jobs.read_text()))

    records = json.loads(args.metadata.read_text()) if args.metadata.exists() else []
    result = collect(api, runs, args.cache, records)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n")


if __name__ == "__main__":
    main()
