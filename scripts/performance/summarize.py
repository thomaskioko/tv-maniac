#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

UNSTABLE_CV = 0.10
HEADER = ("Benchmark", "Metric", "P50", "P90", "CV", "Runs")
DEFAULT_OUTPUTS = Path(__file__).resolve().parents[2] / "benchmark/build/outputs/managed_device_android_test_additional_output"


def rows(path: str) -> list[tuple[str, ...]]:
    with open(path) as file:
        benchmarks = json.load(file)["benchmarks"]
    if not benchmarks:
        sys.exit(f"{path}: no benchmarks")
    result = []
    for benchmark in benchmarks:
        name = f"{benchmark['className'].rsplit('.', 1)[-1]}.{benchmark['name']}"
        for metric, values in benchmark["metrics"].items():
            cv = values["coefficientOfVariation"]
            flag = " unstable" if cv > UNSTABLE_CV else ""
            result.append((name, metric, f"{values['median']:.2f}", "", f"{cv:.3f}{flag}", str(len(values["runs"]))))
        sampled = sorted(benchmark["sampledMetrics"].items(), key=lambda item: item[0] != "frameOverrunMs")
        for metric, values in sampled:
            result.append((name, metric, f"{values['P50']:.2f}", f"{values['P90']:.2f}", "", str(len(values["runs"]))))
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description="Summarize benchmarkData.json files as a Markdown table")
    parser.add_argument("files", nargs="*", metavar="benchmarkData.json", help=f"default: every result file under {DEFAULT_OUTPUTS}")
    files = parser.parse_args().files or sorted(map(str, DEFAULT_OUTPUTS.rglob("*-benchmarkData.json")))
    if not files:
        sys.exit(f"{DEFAULT_OUTPUTS}: no benchmarkData.json files, run the benchmarks first")
    table = [row for path in files for row in rows(path)]
    for line in (HEADER, ("---",) * len(HEADER), *table):
        print("| " + " | ".join(line) + " |")


if __name__ == "__main__":
    main()
