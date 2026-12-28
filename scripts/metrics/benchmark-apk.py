"""Keep APK measurements separate from the step times supplied by Actions."""
import argparse
import json
import os
import re
import runpy
import subprocess
import sys
import zipfile
from pathlib import Path

DIRECTORY = Path("build/benchmark-measurements")
GRADLE_APK = Path("benchmark/build/intermediates/apk/nonMinifiedRelease/benchmark-nonMinifiedRelease.apk")
BAZEL_APK = Path("bazel-bin/benchmark/benchmark.apk")
PACKAGE = "com.thomaskioko.tvmaniac.benchmark"


def gradle_values(log):
    tasks = [line for line in log.splitlines() if line.startswith("> Task :")]
    if not tasks:
        raise ValueError("Gradle reported no task outcomes")
    return {"gradleTasks": len(tasks), "gradleFromCache": sum(line.endswith(" FROM-CACHE") for line in tasks)}


def bazel_values(path, log):
    bazel = runpy.run_path(str(Path(__file__).with_name("bazel-build-data.py")))
    values = bazel["step_values"]("apk", bazel["build_metrics"](path))
    # Bazel reports local action reuse separately from disk hits in its process summary.
    hits = re.search(r"^INFO: [^\n]*?([0-9,]+) action cache hits?\b", log, re.M)
    return {
        "actions": values["apk/ran-actions"],
        "cacheHits": values["apk/disk-cache-hits"],
        "actionCacheHits": int(hits.group(1).replace(",", "")) if hits else 0,
        "analysisSeconds": values["apk/analysis-time"],
        "executionSeconds": values["apk/execution-time"],
        "criticalPathSeconds": values["apk/critical-path"],
    }


def check_apk(badging):
    lines = badging.splitlines()
    if not lines[0].startswith(f"package: name='{PACKAGE}' ") or "compileSdkVersion='37'" not in lines[0]:
        raise ValueError("Unexpected benchmark application ID or compile SDK")
    for line in ("sdkVersion:'29'", "targetSdkVersion:'37'", "native-code: 'x86_64'"):
        if line not in lines:
            raise ValueError(f"Expected {line} in the benchmark APK")
    permissions = sorted(re.findall(r"^uses-permission: name='([^']+)'", badging, re.M))
    if "android.permission.QUERY_ALL_PACKAGES" not in permissions:
        raise ValueError("The benchmark must be able to find the app")
    return ",".join(permissions)


def identity(tool):
    return {"runId": int(os.environ["GITHUB_RUN_ID"]), "attempt": int(os.environ["GITHUB_RUN_ATTEMPT"]),
            "tool": tool, "scope": "benchmarkApk"}


def check_cache(tool, values, apk):
    if not values["gradleFromCache" if tool == "gradle" else "cacheHits"]:
        raise ValueError(f"{tool} reused no build outputs from the restored cache")
    with zipfile.ZipFile(apk) as package:
        dex = [name for name in package.namelist() if name.endswith(".dex")]
        if not dex or any(b"BenchmarkCacheSeed;" in package.read(name) for name in dex):
            raise ValueError("Expected the benchmark APK without the cache seed class")


def measure(tool, cache):
    temporary = Path(os.environ["RUNNER_TEMP"])
    if tool == "gradle":
        apk = GRADLE_APK
        values = gradle_values((temporary / "gradle.log").read_text())
    else:
        apk = BAZEL_APK
        values = bazel_values(temporary / "bazel.json", (temporary / "bazel.log").read_text())
    if cache == "restored":
        check_cache(tool, values, apk)
    tools = Path(os.environ["ANDROID_HOME"]) / "build-tools/36.1.0"
    subprocess.run([tools / "apksigner", "verify", apk], check=True)
    permissions = check_apk(subprocess.check_output([tools / "aapt", "dump", "badging", apk], text=True))
    libraries = json.loads(Path("bazel/android_maven_lock.json").read_text())
    kotlin = next(item["version"] for item in libraries
                  if item["group"] == "org.jetbrains.kotlin" and item["module"] == "kotlin-stdlib")
    inputs = {
        "image": os.environ["ImageOS"] + "-" + os.environ["ImageVersion"],
        "jdk": "21", "sdk": "37.0", "buildTools": "36.1.0", "kotlin": kotlin, "cache": cache,
        "abi": "x86_64", "permissions": permissions,
    }
    row = {"commit": os.environ["GITHUB_SHA"], "event": os.environ["GITHUB_EVENT_NAME"],
           "metadata": {**identity(tool), "inputs": inputs}, "values": {**values, "apkBytes": apk.stat().st_size}}
    DIRECTORY.mkdir(parents=True, exist_ok=True)
    (DIRECTORY / f"{tool}.json").write_text(json.dumps(row) + "\n")


def measurements():
    for tool in ("gradle", "bazel"):
        path = DIRECTORY / f"{tool}.json"
        if not path.is_file():
            continue
        row = json.loads(path.read_text())
        if row["commit"] != os.environ["GITHUB_SHA"] or any(
                row["metadata"][key] != value for key, value in identity(tool).items()):
            raise ValueError(f"{tool} measurements belong to a different build")
        yield row


def record():
    if os.environ["GITHUB_REF"] != "refs/heads/main" or os.environ["GITHUB_EVENT_NAME"] != "workflow_dispatch":
        raise ValueError("Only manual runs on main can record benchmark measurements")
    for row in measurements():
        path = Path(os.environ["RUNNER_TEMP"]) / "metadata.json"
        path.write_text(json.dumps(row["metadata"]))
        subprocess.run([
            sys.executable, Path(__file__).with_name("append.py"), "performance/baseline-profile-builds.json",
            "--event", row["event"], "--commit", row["commit"], "--metadata-json", path,
        ], input="".join(f"{name},{value}\n" for name, value in row["values"].items()), text=True, check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    build = commands.add_parser("measure")
    build.add_argument("tool", choices=["gradle", "bazel"])
    build.add_argument("--cache", choices=["cold", "restored"], default="cold")
    commands.add_parser("combine")
    commands.add_parser("record")
    args = parser.parse_args()
    if args.command == "measure":
        measure(args.tool, args.cache)
    elif args.command == "combine":
        Path("build").mkdir(exist_ok=True)
        Path("build/measurements.json").write_text(json.dumps(list(measurements())))
    else:
        record()


if __name__ == "__main__":
    main()
