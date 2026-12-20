#!/usr/bin/env python3
import argparse
import json
import re
import sys
import zipfile
from pathlib import Path

KINDS = [("classes", "classKeepRadius", "liveClassCount"), ("fields", "fieldKeepRadius", "liveFieldCount"), ("methods", "methodKeepRadius", "liveMethodCount")]
STEPS = [("shrinking", "DONT_SHRINK"), ("optimization", "DONT_OPTIMIZE"), ("obfuscation", "DONT_OBFUSCATE")]
WATCHED = "classes/optimization"
DROP_POINTS = 1.0
TOP_RULES = 5


def read_report(path):
    text = Path(path).read_text()
    found = re.search(r'<script id="keepradius-data" type="application/json">(.*?)</script>', text, re.S)
    if not found:
        sys.exit(f"{path} has no keepradius-data block")
    return json.loads(found.group(1))


def blocked_by(report, constraint):
    constraints = {c["id"]: set(c["constraints"]) for c in report["keepConstraintsTable"]}
    return [rule for rule in report["keepRuleKeepRadiusTable"] if constraint in constraints[rule["constraintsId"]]]


def scores(report):
    info = report["buildInfo"]
    values = {}
    for kind, radius, live in KINDS:
        for step, constraint in STEPS:
            kept = set()
            for rule in blocked_by(report, constraint):
                kept.update(rule["keepRadius"].get(radius, []))
            values[f"{kind}/{step}"] = round(100 * (1 - len(kept) / info[live]), 2)
    return values


def top_rules(report, root):
    files = {f["id"]: f["filename"] for f in report["fileOriginTable"]}
    rules = sorted(blocked_by(report, "DONT_OPTIMIZE"), key=lambda rule: len(rule["keepRadius"].get("classKeepRadius", [])), reverse=True)
    lines = []
    for rule in rules[:TOP_RULES]:
        filename = files.get(rule["origin"]["fileOriginId"], "")
        where = f"`{filename.removeprefix(root)}:{rule['origin']['lineNumber']}`" if filename.startswith(root) else "a library"
        source = " ".join(rule["source"].split())
        lines.append(f"- {len(rule['keepRadius'].get('classKeepRadius', []))} classes: `{source}`, from {where}")
    return lines


def last_value(path):
    entries = json.loads(Path(path).read_text() or "[]") if Path(path).is_file() else []
    for entry in reversed(entries):
        if WATCHED in entry["values"]:
            return entry["values"][WATCHED]
    return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("report", help="configanalyzer.html of the release build")
    parser.add_argument("--apk", help="print the size of classes.dex in this APK too")
    parser.add_argument("--drop-from", help="print an issue body when the class optimization score dropped from the last entry of this file")
    parser.add_argument("--root", default=str(Path.cwd()) + "/", help="repository folder, removed from rule file paths")
    args = parser.parse_args()

    report = read_report(args.report)
    values = scores(report)
    if args.drop_from:
        last = last_value(args.drop_from)
        now = values[WATCHED]
        if last is not None and last - now > DROP_POINTS:
            print(f"The R8 class optimization score dropped from {last}% to {now}%. A keep rule now stops R8 from optimizing more classes.\n")
            print("The rules that keep the most classes from optimization:\n")
            print("\n".join(top_rules(report, args.root)))
        return
    for metric, value in values.items():
        print(f"{metric},{value}")
    if args.apk:
        with zipfile.ZipFile(args.apk) as apk:
            print(f"classes.dex,{apk.getinfo('classes.dex').file_size}")


if __name__ == "__main__":
    main()
