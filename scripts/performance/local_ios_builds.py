#!/usr/bin/env python3
from __future__ import annotations

import argparse
import csv
import re
import statistics
import subprocess
import sys
import time
from pathlib import Path

SETTINGS_VIEW = "ios/Packages/Settings/Sources/Settings/SettingsView.swift"
SETTINGS_ANCHOR = ".id(store.fontSizePercent)"
AUTH_MANAGER = "data/account-manager/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/accountmanager/api/AuthManager.kt"
CASES = ("no-change", "swift", "kotlin-private", "kotlin-public")
TOOLS = ("gradle", "bazel")
WORK = {
    "gradle": re.compile(r"^\d+ actionable tasks?:.*", re.M),
    "bazel": re.compile(r"^(?:INFO: )?\d+ process(?:es)?:.*", re.M),
}


def edited(case: str, text: str, number: int) -> str:
    if case == "swift":
        if text.count(SETTINGS_ANCHOR) != 1:
            sys.exit(f"{SETTINGS_VIEW}: expected one {SETTINGS_ANCHOR}")
        return text.replace(SETTINGS_ANCHOR, f".id(store.fontSizePercent + {number})")
    visibility = case.removeprefix("kotlin-")
    return f"{text}\n{visibility} fun buildTimeProbe{number}(): Int = {number}\n"


def commands(root: Path, device: str) -> dict[str, list[str]]:
    return {
        "gradle": [
            "xcodebuild", "build", "-project", "ios/tv-maniac.xcodeproj", "-scheme", "tv-maniac", "-configuration", "Debug",
            "-destination", f"platform=iOS Simulator,name={device}", "-derivedDataPath", str(root / "derived_data"),
            "-skipPackagePluginValidation", "-skipMacroValidation",
        ],
        "bazel": ["bazel", f"--output_base={root / 'bazel'}", "build", "--color=no", "--curses=no", "//ios:tv-maniac"],
    }


def build(tool: str, command: list[str], log: Path) -> tuple[float, str]:
    start = time.monotonic()
    with log.open("w") as output:
        code = subprocess.run(command, stdout=output, stderr=subprocess.STDOUT).returncode
    seconds = time.monotonic() - start
    if code:
        sys.exit(f"{tool} failed, see {log}")
    return seconds, (WORK[tool].findall(log.read_text(errors="replace")) or [""])[-1]


def measure(tool: str, command: list[str], case: str, runs: int, logs: Path) -> list[tuple[float, str]]:
    build(tool, command, logs / f"{tool}-{case}-warm.log")
    if case == "no-change":
        return [build(tool, command, logs / f"{tool}-{case}-{run}.log") for run in range(1, runs + 1)]
    source = Path(SETTINGS_VIEW if case == "swift" else AUTH_MANAGER)
    original = source.read_text()
    first = int(time.time())
    try:
        results = []
        for run in range(1, runs + 1):
            source.write_text(edited(case, original, first + run))
            results.append(build(tool, command, logs / f"{tool}-{case}-{run}.log"))
        return results
    finally:
        source.write_text(original)


def main() -> None:
    parser = argparse.ArgumentParser(description="Time the iOS app build after an edit, with Xcode and Gradle and with Bazel.")
    parser.add_argument("root", type=Path, help="folder outside the checkout for the build output and the logs")
    parser.add_argument("--runs", type=int, default=3)
    parser.add_argument("--tool", choices=TOOLS, action="append")
    parser.add_argument("--case", choices=CASES, action="append")
    parser.add_argument("--device", default="iPhone 18 Pro")
    args = parser.parse_args()
    if subprocess.run(["git", "diff", "--quiet", "HEAD"]).returncode:
        sys.exit("Use a checkout with no changes")
    root = args.root.resolve()
    logs = root / "logs"
    logs.mkdir(parents=True, exist_ok=True)
    with (root / "times.csv").open("a", newline="") as file:
        writer = csv.writer(file)
        for tool in args.tool or TOOLS:
            command = commands(root, args.device)[tool]
            for case in args.case or CASES:
                results = measure(tool, command, case, args.runs, logs)
                times = [seconds for seconds, _ in results]
                for run, (seconds, work) in enumerate(results, 1):
                    writer.writerow([tool, case, run, f"{seconds:.1f}", work])
                file.flush()
                print(f"{tool:7} {case:15} median {statistics.median(times):6.1f} s  ({min(times):.1f} to {max(times):.1f})  {results[-1][1]}", flush=True)


if __name__ == "__main__":
    main()
