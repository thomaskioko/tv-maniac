#!/usr/bin/env python3
import argparse
import json
import sys
from pathlib import Path

DISK_CACHE_RUNNER = "disk cache hit"
RAN_EXEC_KINDS = ("Local", "Worker")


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
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("folder", help="folder of build event JSON files, one for each build step, named after the step")
    parser.add_argument("--restored-key", default="", help="the key that the disk cache restore matched, empty when it found none")
    args = parser.parse_args()

    files = sorted(Path(args.folder).glob("*.json"))
    if not files:
        sys.exit(f"No build event files in {args.folder}")
    values = {}
    for path in files:
        values.update(step_values(path.stem, build_metrics(path)))
    values["disk-cache/restored"] = 1 if args.restored_key else 0
    for metric, value in values.items():
        print(f"{metric},{value}")


if __name__ == "__main__":
    main()
