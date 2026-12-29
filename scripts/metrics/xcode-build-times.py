#!/usr/bin/env python3
"""Report the shared build's scheme and target times without publishing Xcode logs."""
import json
import math
import os
import plistlib
import re
import subprocess
import sys
import tempfile
from pathlib import Path


def seconds(row):
    value = row["duration"]
    if not math.isfinite(value) or value < 0:
        raise ValueError("Invalid duration")
    return round(value, 2)


def timings(rows, scheme):
    # The flat report includes commands, paths and machine names even with --redacted.
    main, = [row for row in rows if row["type"] == "main"]
    if main["schema"] != scheme:
        raise ValueError("Unexpected scheme")
    pre_actions = None
    targets = []
    for row in rows:
        if row["type"] != "target":
            continue
        if row["title"] == "Run pre-actions":
            pre_actions = seconds(row)
        match = re.fullmatch(r"Build target ([A-Za-z0-9_.+-]{1,100})", row["title"])
        if match:
            targets.append({"target": match[1], "seconds": seconds(row)})
    targets.sort(key=lambda target: target["seconds"], reverse=True)
    return {"scheme": scheme, "succeeded": main["buildStatus"] == "succeeded",
            "buildSeconds": seconds(main), "preActionSeconds": pre_actions, "slowestTargets": targets[:5]}


def parse_log(parser, log, scheme):
    with tempfile.TemporaryDirectory() as directory:
        report = Path(directory) / "steps.json"
        subprocess.run([parser, "parse", "--file", log, "--reporter", "flatJson", "--redacted",
                        "--omit_warnings", "--output", report], check=True, timeout=30,
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return timings(json.loads(report.read_bytes()), scheme)


def builds(parser, directory):
    manifest = directory / "LogStoreManifest.plist"
    if not manifest.is_file():
        print("::warning::No Xcode build log manifest", file=sys.stderr)
        return []
    logs = plistlib.loads(manifest.read_bytes())["logs"].values()
    results = []
    for scheme in ("tv-maniac", "Snapshots"):
        title = f"Building project tv-maniac for testing with scheme {scheme}"
        matches = [log for log in logs if log.get("title") == title]
        if not matches:
            print(f"::warning::No build log for {scheme}", file=sys.stderr)
            continue
        try:
            latest = max(matches, key=lambda log: log["timeStartedRecording"])
            results.append(parse_log(parser, directory / Path(latest["fileName"]).name, scheme))
        except (OSError, subprocess.SubprocessError, ValueError, KeyError, TypeError):
            print(f"::warning::Could not read build timings for {scheme}", file=sys.stderr)
    return results


def caches():
    return {"compilation": os.environ.get("COMPILATION_CACHE", ""),
            "swiftPackages": os.environ.get("SWIFT_PACKAGE_CACHE") == "true"}


def summary(results, cache):
    print("### Xcode build times\n")
    compilation = f"restored from {cache['compilation']}" if cache["compilation"] else "empty"
    packages = "exact match" if cache["swiftPackages"] else "no exact match"
    print(f"Compilation cache: {compilation}. Swift package cache: {packages}.\n")
    print("Target times can overlap. The pre-action prepares or reuses Kotlin frameworks.\n")
    print("| Scheme | Result | Build | Pre-action | Slowest targets |")
    print("|---|---|---:|---:|---|")
    for build in results:
        pre = build["preActionSeconds"]
        duration = "—" if pre is None else f"{pre}s"
        targets = ", ".join(f"{row['target']} {row['seconds']}s" for row in build["slowestTargets"])
        status = "Succeeded" if build["succeeded"] else "Incomplete or failed"
        print(f"| {build['scheme']} | {status} | {build['buildSeconds']}s | {duration} | {targets} |")


if __name__ == "__main__":
    parser, logs, output = sys.argv[1:]
    results = builds(parser, Path(logs))
    if results:
        report = {"revision": os.environ["GITHUB_SHA"], "runId": os.environ["GITHUB_RUN_ID"],
                  "attempt": os.environ["GITHUB_RUN_ATTEMPT"], "xcode": os.environ["XCODE_VERSION"],
                  "caches": caches(), "builds": results}
        Path(output).write_text(json.dumps(report, indent=2) + "\n")
        summary(results, report["caches"])
