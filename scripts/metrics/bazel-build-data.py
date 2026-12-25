#!/usr/bin/env python3
import argparse
import bisect
import gzip
import hashlib
import json
import sys
from pathlib import Path

DISK_CACHE_RUNNER = "disk cache hit"
RAN_EXEC_KINDS = ("Local", "Worker")
PROFILE_MNEMONICS = (
    "KotlinNativeCompile",
    "KotlinNativeCache",
    "KotlinKsp",
    "KotlinNativeLink",
    "SwiftCompile",
    "Genrule",
)


def build_metrics(path):
    for line in Path(path).read_text().splitlines():
        event = json.loads(line)
        if "buildMetrics" in event:
            return event["buildMetrics"]
    sys.exit(f"{path} has no buildMetrics event")


def seconds(duration):
    return round(float(duration.removesuffix("s")), 1) if duration else 0


def milliseconds_as_seconds(milliseconds):
    return round(int(milliseconds) / 1000, 1) if milliseconds else 0


def step_values(step, metrics):
    actions = metrics.get("actionSummary", {})
    runner_counts = actions.get("runnerCount", [])
    runners = {runner["name"]: runner.get("count", 0) for runner in runner_counts}
    timing = metrics.get("timingMetrics", {})
    return {
        f"{step}/critical-path": seconds(timing.get("criticalPathTime")),
        f"{step}/actions": int(actions.get("actionsExecuted", 0)),
        f"{step}/disk-cache-hits": runners.get(DISK_CACHE_RUNNER, 0),
        f"{step}/ran-actions": sum(runner.get("count", 0) for runner in runner_counts if runner.get("execKind") in RAN_EXEC_KINDS),
        f"{step}/wall-time": milliseconds_as_seconds(timing.get("wallTimeInMs")),
        f"{step}/analysis-time": milliseconds_as_seconds(timing.get("analysisPhaseTimeInMs")),
        f"{step}/execution-time": milliseconds_as_seconds(timing.get("executionPhaseTimeInMs")),
    }


def profile_values(step, path):
    # Action processing also includes cache hits. A local/worker spawn acquires resources
    # within its action-processing span. Count the outer action once, not nested worker
    # spans, and sum its elapsed time (concurrent actions can overlap).
    with gzip.open(path, "rt") as handle:
        events = json.load(handle)["traceEvents"]
    acquired = {}
    for event in events:
        if event.get("cat") == "action count (local)" and event.get("name") == "Resources acquired" and event.get("ph") == "X":
            acquired.setdefault((event["pid"], event["tid"]), []).append(event["ts"])
    for times in acquired.values():
        times.sort()
    counts = dict.fromkeys(PROFILE_MNEMONICS, 0)
    elapsed = dict.fromkeys(PROFILE_MNEMONICS, 0)
    for event in events:
        mnemonic = event.get("args", {}).get("mnemonic")
        if event.get("cat") != "action processing" or event.get("ph") != "X" or mnemonic not in counts:
            continue
        times = acquired.get((event["pid"], event["tid"]), [])
        start = event["ts"]
        index = bisect.bisect_left(times, start)
        if index < len(times) and times[index] < start + event["dur"]:
            counts[mnemonic] += 1
            elapsed[mnemonic] += event["dur"]
    return {
        key: value
        for mnemonic in PROFILE_MNEMONICS
        for key, value in (
            (f"{step}/{mnemonic}/executed-count", counts[mnemonic]),
            (f"{step}/{mnemonic}/action-seconds", round(elapsed[mnemonic] / 1_000_000, 1)),
        )
    }


def framework_header_hashes(folder):
    # Keep hashes as strings in metadata, not numeric chart values.
    return {
        path.relative_to(folder).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest()
        for path in sorted(folder.glob("*.framework/Headers/**/*"))
        if path.is_file()
    }



def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("folder", help="folder of build event JSON files, one for each build step, named after the step")
    parser.add_argument("--restored-key", default="", help="the key that the disk cache restore matched, empty when it found none")
    parser.add_argument("--profile", type=Path, help="trace profile for build.json (omit for older build events)")
    parser.add_argument("--headers-dir", type=Path, help="copied frameworks, for header SHA-256 metadata")
    parser.add_argument("--metadata-output", type=Path, help="write non-numeric build metadata outside the event JSON folder")
    args = parser.parse_args()
    if args.headers_dir and not args.metadata_output:
        parser.error("--headers-dir requires --metadata-output")

    files = sorted(Path(args.folder).glob("*.json"))
    if not files:
        sys.exit(f"No build event files in {args.folder}")
    values = {}
    for path in files:
        values.update(step_values(path.stem, build_metrics(path)))
    if args.profile:
        if not (Path(args.folder) / "build.json").is_file():
            parser.error("--profile requires build.json")
        values.update(profile_values("build", args.profile))
    if args.metadata_output:
        metadata = {"restoredCacheKey": args.restored_key}
        if args.headers_dir:
            headers = framework_header_hashes(args.headers_dir)
            if not headers:
                sys.exit(f"No framework headers in {args.headers_dir}")
            metadata["frameworkHeaderSha256"] = headers
        args.metadata_output.write_text(json.dumps(metadata, indent=2) + "\n")
    values["disk-cache/restored"] = 1 if args.restored_key else 0
    for metric, value in values.items():
        print(f"{metric},{value}")


if __name__ == "__main__":
    main()
