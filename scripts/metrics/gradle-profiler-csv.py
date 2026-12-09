#!/usr/bin/env python3
import argparse
import csv
import math
import statistics
import sys

HEADER = ["Scenario", "Tool", "Tasks", "Phase", "Iteration", "Sample", "Duration", "Count"]
SAMPLE = "total execution time"


def p90(values):
    ordered = sorted(values)
    return ordered[math.ceil(0.9 * len(ordered)) - 1]


def measured_times(rows):
    times = {}
    for row in rows:
        if len(row) != len(HEADER):
            sys.exit(f"Expected {len(HEADER)} columns, found {len(row)}: {','.join(row)}")
        scenario, _, _, phase, _, sample, duration, _ = row
        if phase == "MEASURE" and sample == SAMPLE:
            times.setdefault(scenario, []).append(float(duration) / 1000)
    return times


def main():
    parser = argparse.ArgumentParser(description="Print the median and P90 build time of each scenario in seconds")
    parser.add_argument("file", help="benchmark.csv written with --csv-format long")
    args = parser.parse_args()

    with open(args.file, newline="") as handle:
        rows = list(csv.reader(handle))
    if not rows or rows[0] != HEADER:
        sys.exit(f"{args.file} is not a long format benchmark.csv")
    times = measured_times(rows[1:])
    if not times:
        sys.exit(f"{args.file} has no measured builds")
    for scenario, values in times.items():
        print(f"{scenario}/median,{statistics.median(values):.2f}")
        print(f"{scenario}/p90,{p90(values):.2f}")


if __name__ == "__main__":
    main()
