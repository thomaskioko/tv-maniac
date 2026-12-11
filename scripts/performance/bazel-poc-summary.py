"""Prints the step times, Bazel critical paths and retried targets of each Bazel POC run.

Usage: python3 scripts/performance/bazel-poc-summary.py <run-list-file>
The run list has one "scenario n run-id" line for each run (bazel-poc-runs.sh writes it).
"""
import json
import re
import statistics
import subprocess
import sys
from datetime import datetime

STEPS = {
    "Setup Bazel": "restore",
    "Restore the Bazel disk cache": "restore",
    "Save the Bazel disk cache": "save",
    "Start the Bazel server": "server",
    "Wait for the simulator": "sim-wait",
    "Build": "build",
    "Run Snapshot Tests": "test",
}
ANSI = re.compile(r"\x1b\[[0-9;]*m")


def minutes(start, end):
    fmt = "%Y-%m-%dT%H:%M:%SZ"
    return round((datetime.strptime(end, fmt) - datetime.strptime(start, fmt)).total_seconds() / 60, 1)


def job_log(job_id):
    log = subprocess.check_output(
        ["gh", "api", "--allow-escape-sequences", f"repos/{{owner}}/{{repo}}/actions/jobs/{job_id}/logs"],
        text=True,
    )
    return ANSI.sub("", log)


def job_row(job):
    row = {"total": minutes(job["startedAt"], job["completedAt"]), "result": job["conclusion"]}
    for step in job["steps"]:
        # "Post Setup Bazel" saves the cache at the end of the job: not the restore.
        if step["name"].startswith("Post ") or not step.get("completedAt"):
            continue
        for name, key in STEPS.items():
            if name in step["name"]:
                row[key] = round(row.get(key, 0) + minutes(step["startedAt"], step["completedAt"]), 1)
    log = job_log(job["databaseId"])
    row["critical-path-s"] = re.findall(r"Critical Path: ([\d.]+)s", log)
    row["retried"] = re.findall(r"(//\S+)\s+FLAKY", log)
    row["cpus"] = next(iter(re.findall(r"CPUs (\d+)", log)), "?")
    return row


def main(run_list):
    totals = {}
    for line in open(run_list):
        parts = line.split()
        if len(parts) != 3:
            continue
        scenario, _, run_id = parts
        jobs = json.loads(subprocess.check_output(["gh", "run", "view", run_id, "--json", "jobs"]))["jobs"]
        for job in jobs:
            if job["conclusion"] == "skipped":
                continue
            if job["status"] != "completed":
                print(scenario, run_id, job["name"], "running")
                continue
            row = job_row(job)
            print(f"{scenario} {run_id} {job['name']:22} {row}")
            totals.setdefault((scenario, job["name"]), []).append(row["total"])
    print()
    for (scenario, name), values in sorted(totals.items()):
        print(
            f"{scenario:12} {name:22} median {statistics.median(values):5.1f}"
            f"  min {min(values):5.1f}  max {max(values):5.1f}  runs {values}"
        )


if __name__ == "__main__":
    main(sys.argv[1])
