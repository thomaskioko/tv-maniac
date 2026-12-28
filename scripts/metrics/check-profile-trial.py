"""Check fresh Android test results and report changes against the committed profiles."""
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

TESTS = {"generateStartupProfile", "generateBaselineProfile"}
PACKAGES = {"App": "Lcom/thomaskioko/", "OkHttp": "Lokhttp3/", "Ktor": "Lio/ktor/",
            "Ktor OkHttp engine": "Lio/ktor/client/engine/okhttp/"}


def check_tests(directory, started):
    passed = set()
    for report in directory.rglob("TEST-*.xml"):
        if report.stat().st_mtime_ns <= started:
            continue
        for case in ET.parse(report).iter("testcase"):
            if not case.get("classname", "").endswith(".BaselineProfileGenerator"):
                continue
            if any(case.find(issue) is not None for issue in ("failure", "error", "skipped")):
                raise ValueError(f"Profile test did not pass: {case.get('name')}")
            passed.add(case.get("name"))
    if not TESTS <= passed:
        raise ValueError(f"Missing profile tests: {sorted(TESTS - passed)}")


def rules(text):
    return {line.strip() for line in text.splitlines() if line.strip() and not line.lstrip().startswith("#")}


def package_counts(entries):
    classes = [entry.lstrip("HSP") for entry in entries]
    return {label: sum(name.startswith(prefix) for name in classes) for label, prefix in PACKAGES.items()}


def report_profile(path, started):
    if path.stat().st_mtime_ns <= started:
        raise ValueError(f"Stale profile: {path}")
    current = rules(path.read_text())
    if not current:
        raise ValueError(f"Empty profile: {path}")
    previous = rules(subprocess.check_output(["git", "show", f"HEAD:{path}"], text=True))
    missing = package_counts(previous - current)
    extra = package_counts(current - previous)
    print(f"### {path.name}\n")
    print(f"{len(current)} rules, {len(previous - current)} missing and {len(current - previous)} added compared with this commit.\n")
    print("| Package | Missing | Added |")
    print("| --- | --- | --- |")
    for package in PACKAGES:
        print(f"| {package} | {missing[package]} | {extra[package]} |")
    print()


if __name__ == "__main__":
    start = Path(sys.argv[1]).stat().st_mtime_ns
    check_tests(Path("benchmark/build/outputs/androidTest-results"), start)
    for profile in ("baseline-prof.txt", "startup-prof.txt"):
        report_profile(Path("app/src/main/generated/baselineProfiles") / profile, start)
