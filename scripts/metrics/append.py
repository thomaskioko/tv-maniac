#!/usr/bin/env python3
import argparse
import csv
import json
import math
import os
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

BRANCH = "metrics"
BOT = "github-actions[bot]"
BOT_EMAIL = "41898282+github-actions[bot]@users.noreply.github.com"
ATTEMPTS = 3
PROFILE_BUILDS = "performance/baseline-profile-builds.json"
PROFILE_KEY = ("runId", "attempt", "scope", "tool")


def git(*args, cwd=None, check=True):
    env = {**os.environ, "GIT_AUTHOR_NAME": BOT, "GIT_AUTHOR_EMAIL": BOT_EMAIL, "GIT_COMMITTER_NAME": BOT, "GIT_COMMITTER_EMAIL": BOT_EMAIL}
    return subprocess.run(["git", *args], cwd=cwd, env=env, check=check, text=True, capture_output=True)


def number(text):
    try:
        value = int(text)
    except ValueError:
        value = float(text)
    if not math.isfinite(value):
        sys.exit(f"Not a finite number: {text}")
    return value


def stdin_entries(event, commit):
    values = {}
    for line in sys.stdin.read().splitlines():
        if line.strip():
            metric, value = line.rsplit(",", 1)
            values[metric] = number(value)
    if not values:
        sys.exit("No metric lines on stdin")
    return [{"date": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"), "commit": commit, "event": event, "values": values}]


def sheet_entries(path):
    runs = {}
    with open(path, newline="") as handle:
        for date, commit, event, metric, value in csv.reader(handle):
            run = runs.setdefault((date, commit), {"date": date, "commit": commit, "event": event, "values": {}})
            run["values"][metric] = number(value)
    return sorted(runs.values(), key=lambda run: run["date"])


def open_checkout(remote, checkout):
    if checkout.exists():
        git("worktree", "remove", "--force", str(checkout))
    found = git("ls-remote", "--exit-code", "--heads", remote, BRANCH, check=False)
    if found.returncode == 0:
        git("fetch", remote, BRANCH)
        git("worktree", "add", "-B", BRANCH, str(checkout), "FETCH_HEAD")
    elif found.returncode == 2:
        git("worktree", "add", "--orphan", "-b", BRANCH, str(checkout))
    else:
        sys.exit(found.stderr)


def push(remote, checkout):
    for attempt in range(ATTEMPTS):
        pushed = git("push", remote, f"HEAD:{BRANCH}", cwd=checkout, check=False)
        if pushed.returncode == 0:
            return
        if attempt == ATTEMPTS - 1:
            sys.exit(pushed.stderr)
        git("fetch", remote, BRANCH, cwd=checkout)
        git("rebase", "FETCH_HEAD", cwd=checkout)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("file")
    parser.add_argument("--event")
    parser.add_argument("--commit")
    parser.add_argument("--metadata-json", type=Path, help="optional JSON object for non-numeric run metadata")
    parser.add_argument("--import-sheet-csv")
    parser.add_argument("--checkout", default="build/metrics-branch", type=Path)
    parser.add_argument("--remote", default="origin")
    args = parser.parse_args()

    if args.import_sheet_csv:
        if args.metadata_json:
            parser.error("--metadata-json cannot be used with --import-sheet-csv")
        added, imported = sheet_entries(args.import_sheet_csv), True
    elif args.event and args.commit:
        added, imported = stdin_entries(args.event, args.commit), False
        if args.metadata_json:
            metadata = json.loads(args.metadata_json.read_text())
            if not isinstance(metadata, dict):
                parser.error("--metadata-json must contain an object")
            added[0]["metadata"] = metadata
    else:
        parser.error("--event and --commit are required unless --import-sheet-csv is given")

    if args.file == PROFILE_BUILDS:
        key = added[0].get("metadata", {})
        if not all(key.get(field) for field in PROFILE_KEY):
            parser.error("Profile builds require --metadata-json with runId, attempt, scope and tool")

    open_checkout(args.remote, args.checkout)
    target = args.checkout / args.file
    existing = json.loads(target.read_text()) if target.exists() else []
    if args.file == PROFILE_BUILDS:
        for entry in existing:
            if all(str(entry.get("metadata", {}).get(field)) == str(key[field]) for field in PROFILE_KEY):
                return
    if imported:
        known = {(entry["date"], entry["commit"]) for entry in existing}
        added = [entry for entry in added if (entry["date"], entry["commit"]) not in known]
        if not added:
            return
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(added + existing if imported else existing + added, indent=2) + "\n")
    git("add", args.file, cwd=args.checkout)
    git("commit", "-m", f"Update {args.file}", cwd=args.checkout)
    push(args.remote, args.checkout)


if __name__ == "__main__":
    main()
