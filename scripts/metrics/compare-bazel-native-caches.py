#!/usr/bin/env python3
"""Summarize matched Kotlin/Native cache benchmarks; reject incomplete comparisons."""

import argparse
import csv
import json
import math
from pathlib import Path
from statistics import median

METRICS = [
    ("Wall time (s)", "build/wall-time"),
    ("Critical path (s)", "build/critical-path"),
    ("Execution time (s)", "build/execution-time"),
    ("Executed actions", "build/ran-actions"),
    ("Disk cache hits", "build/disk-cache-hits"),
]
for mnemonic in ("KotlinNativeCompile", "KotlinNativeCache", "KotlinNativeLink", "KotlinKsp", "SwiftCompile"):
    METRICS.extend([
        (f"{mnemonic} actions", f"build/{mnemonic}/executed-count"),
        (f"{mnemonic} action-seconds", f"build/{mnemonic}/action-seconds"),
    ])


def key_values(path):
    values = {}
    for line in path.read_text().splitlines():
        key, value = line.split("=", 1)
        if key in values:
            raise ValueError(f"{path}: duplicate field {key}")
        values[key] = value
    return values


def read_run(root, mode, repetition, expected):
    folder = root / f"bazel-benchmark-summary-native-{mode}-{repetition}"
    env = key_values(folder / "environment.txt")
    seed = key_values(folder / "seed.env")
    for key, value in {**expected, "native_caches": mode}.items():
        if env.get(key) != value:
            raise ValueError(f"{folder}: expected {key}={value}, found {env.get(key)}")
    for key in ("baseline", "native_caches", "ksp_classpath", "bazel_version", "xcode_version"):
        if not seed.get(key) or seed[key] != env.get(key):
            raise ValueError(f"{folder}: seed and measurement differ for {key}")

    metadata = json.loads((folder / "summary/metadata.json").read_text())
    headers = metadata.get("frameworkHeaderSha256")
    if not isinstance(headers, dict) or not headers:
        raise ValueError(f"{folder}: missing framework header hashes")
    if env.get("cache_key") and metadata.get("restoredCacheKey") != env["cache_key"]:
        raise ValueError(f"{folder}: unexpected restored cache key")

    with (folder / "summary/metrics.csv").open(newline="") as handle:
        values = {key: float(value) for key, value in csv.reader(handle)}
    for _, key in METRICS:
        if key not in values or not math.isfinite(values[key]) or values[key] < 0:
            raise ValueError(f"{folder}: missing or invalid {key}")
    for key in ("runner_cpus", "runner_memory_bytes"):
        if int(env[key]) <= 0:
            raise ValueError(f"{folder}: invalid {key}")
    return env, headers, values


def format_range(values):
    return f"{median(values):g} [{min(values):g}, {max(values):g}]"


def compare(root, baseline, candidate, ksp_classpath, repetitions):
    runs = {mode: [
        read_run(root, mode, rep, {"baseline": baseline, "commit": candidate, "ksp_classpath": ksp_classpath})
        for rep in range(1, repetitions + 1)
    ] for mode in ("true", "false")}
    all_runs = runs["true"] + runs["false"]
    if len({(env["bazel_version"], env["xcode_version"]) for env, _, _ in all_runs}) != 1:
        raise ValueError("Bazel/Xcode versions differ between measured runs")
    if any(headers != all_runs[0][1] for _, headers, _ in all_runs):
        raise ValueError("Framework header hashes differ for the same candidate")
    keys = {mode: {env.get("cache_key", "") for env, _, _ in group} for mode, group in runs.items()}
    if any(len(mode_keys) != 1 for mode_keys in keys.values()) or ((keys["true"] & keys["false"]) - {""}):
        raise ValueError("Each mode must use its own immutable baseline cache")

    hardware = {(env["runner_cpus"], env["runner_memory_bytes"]) for env, _, _ in all_runs}
    lines = [
        "## Kotlin/Native static cache comparison",
        "",
        f"Baseline: `{baseline}`  ",
        f"Candidate: `{candidate}`  ",
        f"KSP classpath: `{ksp_classpath}` · {repetitions} independent run(s) per mode",
        "",
        "Every measured run matched its seed settings and the candidate framework headers.",
        "Values are median [min, max]; change is disabled minus enabled. Action-seconds can overlap.",
        "",
        "| Metric | Enabled | Disabled | Change |",
        "|---|---:|---:|---:|",
    ]
    for label, key in METRICS:
        on = [values[key] for _, _, values in runs["true"]]
        off = [values[key] for _, _, values in runs["false"]]
        delta = median(off) - median(on)
        pct = f" ({100 * delta / median(on):+.1f}%)" if median(on) else ""
        lines.append(f"| {label} | {format_range(on)} | {format_range(off)} | {delta:+g}{pct} |")
    lines.extend(["", "Runner hardware observed: " + ", ".join(f"{cpu} CPUs, {int(memory) / 2**30:g} GiB" for cpu, memory in sorted(hardware)) + "."])
    if len(hardware) != 1:
        lines.append("**Warning:** Runner CPU/memory differed; repeat before drawing a performance conclusion.")
    if repetitions < 3:
        lines.append("**Smoke test only:** use three repetitions for a decision.")
    if any(values["build/KotlinNativeCache/executed-count"] for _, _, values in runs["false"]):
        lines.append("**Warning:** Native cache actions executed with caches disabled; inspect the trace before drawing conclusions.")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", type=Path)
    parser.add_argument("--baseline", required=True)
    parser.add_argument("--candidate", required=True)
    parser.add_argument("--ksp-classpath", choices=("full", "header"), default="full")
    parser.add_argument("--repetitions", type=int, choices=(1, 3), default=3)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    try:
        report = compare(args.root, args.baseline, args.candidate, args.ksp_classpath, args.repetitions)
    except (OSError, ValueError, KeyError) as error:
        parser.error(str(error))
    if args.output:
        args.output.write_text(report)
    else:
        print(report, end="")


if __name__ == "__main__":
    main()
