#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

UNSTABLE_CV = 0.10
HEADER = ("Benchmark", "Metric", "P50", "P90", "CV", "Runs")
DEFAULT_OUTPUTS = Path(__file__).resolve().parents[2] / "benchmark/build/outputs/managed_device_android_test_additional_output"


def load(path: str) -> list[dict]:
    with open(path) as file:
        benchmarks = json.load(file)["benchmarks"]
    if not benchmarks:
        sys.exit(f"{path}: no benchmarks")
    return benchmarks


def name(benchmark: dict) -> str:
    return f"{benchmark['className'].rsplit('.', 1)[-1]}.{benchmark['name']}"


def p90(runs: list[float]) -> float:
    ordered = sorted(runs)
    index = 0.9 * (len(ordered) - 1)
    low = int(index)
    high = min(low + 1, len(ordered) - 1)
    return ordered[low] + (ordered[high] - ordered[low]) * (index - low)


def csv_lines(path: str) -> list[str]:
    result = []
    for benchmark in load(path):
        prefix = name(benchmark)
        for metric, values in benchmark["metrics"].items():
            result += [f"{prefix}/{metric}/median,{values['median']:.2f}", f"{prefix}/{metric}/p90,{p90(values['runs']):.2f}"]
        for metric, values in benchmark["sampledMetrics"].items():
            result += [f"{prefix}/{metric}/median,{values['P50']:.2f}", f"{prefix}/{metric}/p90,{values['P90']:.2f}"]
    return result


def rows(path: str) -> list[tuple[str, ...]]:
    result = []
    for benchmark in load(path):
        label = name(benchmark)
        for metric, values in benchmark["metrics"].items():
            cv = values["coefficientOfVariation"]
            flag = " unstable" if cv > UNSTABLE_CV else ""
            result.append((label, metric, f"{values['median']:.2f}", "", f"{cv:.3f}{flag}", str(len(values["runs"]))))
        sampled = sorted(benchmark["sampledMetrics"].items(), key=lambda item: item[0] != "frameOverrunMs")
        for metric, values in sampled:
            result.append((label, metric, f"{values['P50']:.2f}", f"{values['P90']:.2f}", "", str(len(values["runs"]))))
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description="Summarize benchmarkData.json files as a Markdown table")
    parser.add_argument("files", nargs="*", metavar="benchmarkData.json", help=f"default: every result file under {DEFAULT_OUTPUTS}")
    parser.add_argument("--csv", action="store_true", help="print benchmark/metric/median and p90,value lines for scripts/metrics/append.py")
    args = parser.parse_args()
    files = args.files or sorted(map(str, DEFAULT_OUTPUTS.rglob("*-benchmarkData.json")))
    if not files:
        sys.exit(f"{DEFAULT_OUTPUTS}: no benchmarkData.json files, run the benchmarks first")
    if args.csv:
        print("\n".join(line for path in files for line in csv_lines(path)))
        return
    table = [row for path in files for row in rows(path)]
    for line in (HEADER, ("---",) * len(HEADER), *table):
        print("| " + " | ".join(line) + " |")


if __name__ == "__main__":
    main()
