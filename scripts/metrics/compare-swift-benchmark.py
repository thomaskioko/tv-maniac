#!/usr/bin/env python3
"""Compare matching nightly/explicit KSP scenarios. A nightly sample is not a decision."""
import argparse
import csv
import json
from pathlib import Path
from statistics import median


def read(folder, mode, scenario, repetition):
    env = dict(line.split("=", 1) for line in (folder / "environment.txt").read_text().splitlines())
    seed = dict(line.split("=", 1) for line in (folder / "seed.env").read_text().splitlines())
    for key in ("baseline", "native_caches", "ksp_classpath", "bazel_version", "xcode_version"):
        if not env.get(key) or seed.get(key) != env[key]:
            raise ValueError(f"{folder}: mismatched seed {key}")
    for key, value in {"ksp_classpath": mode, "native_caches": "true",
                       "scenario": scenario, "repetition": str(repetition), "commit": env["baseline"]}.items():
        if env.get(key) != value:
            raise ValueError(f"{folder}: wrong {key}")
    meta = json.loads((folder / "summary/metadata.json").read_text())
    if not env.get("cache_key") or meta.get("restoredCacheKey") != env["cache_key"]:
        raise ValueError(f"{folder}: wrong cache key")
    values = dict((key, float(value)) for key, value in csv.reader((folder / "summary/metrics.csv").open()))
    return env, meta["frameworkHeaderSha256"], values


def compare(root, repetitions, suite):
    scenarios = ["warm", "swift-settings", "kotlin-private"] if suite == "nightly" else [
        "warm", "swift-settings", "swift-components", "swift-core", "kotlin-private", "kotlin-api"
    ]
    print("## Swift and KSP classpath benchmark\n")
    print("Median of independent disk-cache restores; action-seconds overlap.\n")
    if repetitions == 1:
        print("**Nightly smoke sample:** repeat three times before changing defaults.\n")
    print("| Scenario | Metric | Full | Header | Delta |")
    print("|---|---|---:|---:|---:|")
    hardware = set()
    for scenario in scenarios:
        runs = {}
        for mode in ("full", "header"):
            runs[mode] = [read(root / f"swift-benchmark-{mode}" / f"{scenario}-{rep}" / "bazel-benchmark-events",
                               mode, scenario, rep) for rep in range(1, repetitions + 1)]
        all_runs = runs["full"] + runs["header"]
        if len({tuple(env[key] for key in ("baseline", "bazel_version", "xcode_version", "patch_hash"))
                for env, _, _ in all_runs}) != 1:
            raise ValueError(f"{scenario}: source or toolchains differ")
        if any(headers != all_runs[0][1] for _, headers, _ in all_runs):
            raise ValueError(f"{scenario}: framework headers differ")
        if {env["cache_key"] for env, _, _ in runs["full"]} & {env["cache_key"] for env, _, _ in runs["header"]}:
            raise ValueError(f"{scenario}: shared KSP mode caches")
        hardware.update((env["runner_cpus"], env["runner_memory_bytes"]) for env, _, _ in all_runs)
        for key in ("wall-time", "analysis-time", "critical-path", "SwiftCompile/executed-count",
                    "SwiftCompile/action-seconds", "KotlinKsp/executed-count", "KotlinKsp/action-seconds",
                    "KotlinNativeCompile/executed-count", "KotlinNativeLink/action-seconds"):
            full, header = (median(values[f"build/{key}"] for _, _, values in runs[mode]) for mode in ("full", "header"))
            print(f"| {scenario} | {key} | {full:g} | {header:g} | {header-full:+g} |")
    if len(hardware) != 1:
        print("\n**Warning:** runner CPU/memory differs; do not treat this as a controlled timing comparison.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", type=Path)
    parser.add_argument("repetitions", type=int, choices=(1, 3))
    parser.add_argument("suite", choices=("nightly", "all"))
    args = parser.parse_args()
    compare(args.root, args.repetitions, args.suite)
