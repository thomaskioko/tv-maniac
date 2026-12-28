#!/usr/bin/env python3
import argparse
import bisect
import csv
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
    "SwiftPrecompileCModule",
    "ObjcLink",
    "BundleApp",
    "ProcessAndSign",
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


def profile_actions(path, mnemonics=PROFILE_MNEMONICS):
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
    critical = {}
    for event in events:
        if event.get("cat") == "critical path component" and event.get("ph") == "X":
            critical.setdefault((event["pid"], event["name"]), []).append(event)
    actions = []
    for event in events:
        mnemonic = event.get("args", {}).get("mnemonic")
        if event.get("cat") != "action processing" or event.get("ph") != "X" or mnemonic not in mnemonics:
            continue
        times = acquired.get((event["pid"], event["tid"]), [])
        start = event["ts"]
        index = bisect.bisect_left(times, start)
        if index < len(times) and times[index] < start + event["dur"]:
            # Bazel records the critical component inside the outer action
            # processing span; timestamps/durations need not be identical.
            components = critical.get((event["pid"], "action '" + event.get("name", "") + "'"), [])
            critical_us = sum(max(0, min(start + event["dur"], c["ts"] + c["dur"]) - max(start, c["ts"]))
                              for c in components)
            actions.append({
                "mnemonic": mnemonic, "target": event.get("args", {}).get("target", ""),
                "name": event.get("name", ""), "output": event.get("out", ""),
                "seconds": event["dur"] / 1_000_000,
                "critical_path_seconds": critical_us / 1_000_000,
            })
    return actions


def profile_values(step, path, actions_output=None):
    actions = profile_actions(path)
    if actions_output:
        with actions_output.open("w", newline="") as handle:
            writer = csv.DictWriter(handle, fieldnames=["mnemonic", "target", "name", "output", "seconds", "critical_path_seconds"])
            writer.writeheader()
            writer.writerows(sorted(actions, key=lambda action: -action["seconds"]))
    counts = dict.fromkeys(PROFILE_MNEMONICS, 0)
    elapsed = dict.fromkeys(PROFILE_MNEMONICS, 0.0)
    critical = dict.fromkeys(PROFILE_MNEMONICS, 0.0)
    for action in actions:
        mnemonic = action["mnemonic"]
        counts[mnemonic] += 1
        elapsed[mnemonic] += action["seconds"]
        critical[mnemonic] += action["critical_path_seconds"]
    return {
        key: value
        for mnemonic in PROFILE_MNEMONICS
        for key, value in (
            (f"{step}/{mnemonic}/executed-count", counts[mnemonic]),
            (f"{step}/{mnemonic}/action-seconds", round(elapsed[mnemonic], 1)),
            (f"{step}/{mnemonic}/critical-path-action-seconds", round(critical[mnemonic], 1)),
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
    parser.add_argument("--summary-file", help="append build and test times to the CI step summary")
    parser.add_argument("--restored-key", default="", help="the key that the disk cache restore matched, empty when it found none")
    parser.add_argument("--profile", type=Path, help="trace profile for build.json (omit for older build events)")
    parser.add_argument("--actions-output", type=Path, help="write individual executed actions as CSV")
    parser.add_argument("--headers-dir", type=Path, help="copied frameworks, for header SHA-256 metadata")
    parser.add_argument("--metadata-output", type=Path, help="write non-numeric build metadata outside the event JSON folder")
    args = parser.parse_args()
    if args.actions_output and not args.profile:
        parser.error("--actions-output requires --profile")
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
        values.update(profile_values("build", args.profile, args.actions_output))
    if args.metadata_output:
        metadata = {"restoredCacheKey": args.restored_key}
        if args.headers_dir:
            headers = framework_header_hashes(args.headers_dir)
            if not headers:
                sys.exit(f"No framework headers in {args.headers_dir}")
            metadata["frameworkHeaderSha256"] = headers
            values["build/framework-header-bytes"] = sum((args.headers_dir / path).stat().st_size for path in headers)
        args.metadata_output.write_text(json.dumps(metadata, indent=2) + "\n")
    values["disk-cache/restored"] = 1 if args.restored_key else 0
    if args.summary_file:
        try:
            with open(args.summary_file, "a") as report:
                for step in ("build", "test"):
                    if f"{step}/wall-time" in values:
                        print(f"- Bazel {step} took {values[f'{step}/wall-time']}s, "
                              f"with {values[f'{step}/critical-path']}s on the critical path, "
                              f"{values[f'{step}/disk-cache-hits']} disk cache hits and "
                              f"{values[f'{step}/ran-actions']} local or worker actions.", file=report)
        except OSError:
            print("::warning::Could not write the Bazel step summary", file=sys.stderr)
    for metric, value in values.items():
        print(f"{metric},{value}")


if __name__ == "__main__":
    main()
