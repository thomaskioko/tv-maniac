#!/usr/bin/env python3
import argparse
import json
import os
import re
import subprocess
from datetime import datetime, timezone
from pathlib import Path


def scheduled_workflows(directory):
    workflows = []
    for path in sorted(Path(directory).glob("*.yml")):
        text = path.read_text()
        cron = re.search(r"^\s*-?\s*cron:\s*['\"]([^'\"]+)['\"]", text, re.MULTILINE)
        name = re.search(r"^name:\s*(.+?)\s*$", text, re.MULTILINE)
        if cron:
            workflows.append({"name": name.group(1).strip("'\"") if name else path.stem, "file": path.name, "cron": cron.group(1)})
    return workflows


def latest_main_run(runs, current_run_id=None):
    return next(
        (run for run in runs if run["event"] in ("schedule", "workflow_dispatch") and (current_run_id is None or str(run.get("databaseId")) != str(current_run_id))),
        None,
    )


def last_scheduled_run(file):
    runs = []
    for event in ("schedule", "workflow_dispatch"):
        output = subprocess.run(
            ["gh", "run", "list", "--workflow", file, "--branch", "main", "--event", event, "--limit", "5",
             "--json", "databaseId,conclusion,createdAt,url,event"],
            check=True, text=True, capture_output=True,
        ).stdout
        runs += json.loads(output)
    runs.sort(key=lambda run: run["createdAt"], reverse=True)
    return latest_main_run(runs, os.environ.get("GITHUB_RUN_ID"))


def collect(directory, last_run=last_scheduled_run):
    workflows = []
    for workflow in scheduled_workflows(directory):
        run = last_run(workflow["file"])
        workflows.append({
            **workflow,
            "conclusion": (run or {}).get("conclusion") or None,
            "date": (run or {}).get("createdAt"),
            "url": (run or {}).get("url"),
        })
    return {"generated": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"), "workflows": workflows}


def main():
    parser = argparse.ArgumentParser(description="Write the last scheduled run of each scheduled workflow as JSON.")
    parser.add_argument("output")
    parser.add_argument("--workflows", default=".github/workflows")
    args = parser.parse_args()
    Path(args.output).parent.mkdir(parents=True, exist_ok=True)
    Path(args.output).write_text(json.dumps(collect(args.workflows), indent=2) + "\n")


if __name__ == "__main__":
    main()
