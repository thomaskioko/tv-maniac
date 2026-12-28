"""Export only fixed categories and numeric totals from the first APK build."""
import argparse
import json
import os
import re
import runpy
from pathlib import Path


def category(name):
    # The Gradle task name excludes its project path. Never emit names from
    # either report, which can contain local paths and app configuration.
    for pattern, label in (
        ("ksp|KotlinKsp", "KSP"),
        ("KotlinClasspathFilter", "Classpath filtering"),
        ("KotlinCompile|compile.*Kotlin|compileAndroidMain", "Kotlin compilation"),
        ("Aar|ValidateAAR", "AAR processing"),
        (".*(Dex|Desugar)", "DEX and desugaring"),
        (".*Resource|.*Asset|.*Manifest|.*RClass", "Resources and manifests"),
        ("MavenVersionCheck", "Maven version checks"),
        ("Go(Compile|Link|Stdlib|Toolchain|Protoc)", "Go tools"),
        ("Genrule|generate.*sqldelight", "Code generation"),
        ("package|.*Apk|.*Sign", "Packaging"),
    ):
        if re.match(pattern, name, re.IGNORECASE):
            return label
    return "Other"


def group_times(rows):
    totals = {}
    for name, seconds in rows:
        bucket = totals.setdefault(category(name), {"count": 0, "seconds": 0})
        bucket["count"] += 1
        bucket["seconds"] += seconds
    if not totals:
        raise ValueError("No build work found in the profile")
    for bucket in totals.values():
        bucket["seconds"] = round(bucket["seconds"], 2)
    return totals


def gradle_profile(html):
    # Only the indented rows are individual tasks. Project totals overlap them.
    tasks = re.findall(r'<td class="indentPath">([^<]+)</td>\s*<td class="numeric">([^<]+)</td>', html)

    def duration(value):
        match = re.fullmatch(r"(?:(\d+)h)?(?:(\d+)m)?([\d.]+)s", value.replace(" ", ""))
        if not match:
            raise ValueError("Unexpected Gradle task duration")
        hours, minutes, seconds = match.groups()
        return int(hours or 0) * 3600 + int(minutes or 0) * 60 + float(seconds)

    return {"work": group_times((task.split(":")[-1], duration(value)) for task, value in tasks)}


def worker_counts(log):
    # Bazel 9.3.3 can omit previously evicted workers from the final
    # workerPoolStats. Count events from the first invocation instead.
    pools = {}
    patterns = {
        "created": r"^INFO: Created new .*? (\w+) (?:multiplex-)?worker \(id ",
        "evicted": r"^INFO: Destroying (\w+) (?:multiplex-)?worker \(id .*?KILL_DUE_TO_MEMORY_PRESSURE",
    }
    for event, pattern in patterns.items():
        for name in re.findall(pattern, log, re.MULTILINE):
            counts = pools.setdefault(category(name), {"created": 0, "evicted": 0})
            counts[event] += 1
    return pools


def bazel_profile(folder):
    bazel = runpy.run_path(str(Path(__file__).with_name("bazel-build-data.py")))
    metrics = bazel["build_metrics"](folder / "bazel.json")
    names = {row["mnemonic"] for row in metrics["actionSummary"]["actionData"]}
    actions = bazel["profile_actions"](folder / "benchmark.json.gz", names)
    return {
        "work": group_times((row["mnemonic"], row["seconds"]) for row in actions),
        "workers": worker_counts((folder / "bazel.log").read_text()),
        "workerMemoryMB": int(os.environ["WORKER_MEMORY_MB"]),
    }


def report(profile):
    print("### First build\n")
    print("Parallel tasks and actions overlap. These durations cannot be added to obtain wall time.\n")
    print("| Work | Count | Total seconds |")
    print("| --- | ---: | ---: |")
    for label, row in sorted(profile["work"].items(), key=lambda item: -item[1]["seconds"]):
        print(f"| {label} | {row['count']} | {row['seconds']} |")
    if profile.get("workers"):
        print(f"\nIdle workers can be released above {profile['workerMemoryMB']} MB.\n")
        print("| Worker group | Created | Evicted |")
        print("| --- | ---: | ---: |")
        for label, row in sorted(profile["workers"].items()):
            print(f"| {label} | {row['created']} | {row['evicted']} |")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("tool", choices=("gradle", "bazel"))
    tool = parser.parse_args().tool
    path = Path(f"build/benchmark-measurements/{tool}.json")
    measurement = json.loads(path.read_text())
    if tool == "gradle":
        # Each job starts with a clean checkout. The repeat has not run yet.
        html, = Path("build/reports/profile").glob("profile-*.html")
        profile = gradle_profile(html.read_text())
    else:
        profile = bazel_profile(Path(os.environ["RUNNER_TEMP"]))
    measurement["profile"] = profile
    path.write_text(json.dumps(measurement) + "\n")
    report(profile)
