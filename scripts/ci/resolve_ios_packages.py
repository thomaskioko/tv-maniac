"""Resolve Swift packages before signing, with one clean retry on CI."""
from contextlib import suppress
import json
import os
from pathlib import Path
import shutil
import signal
import subprocess
import sys
import time


PROJECT = Path("ios/tv-maniac.xcodeproj")
PACKAGES = Path("ios/SourcePackages")
PINS = Path("bazel/spm/Package.resolved")
RESOLVED = PROJECT / "project.xcworkspace/xcshareddata/swiftpm/Package.resolved"


def stop(process):
    with suppress(ProcessLookupError):
        os.killpg(process.pid, signal.SIGKILL)
    process.wait()


def read_pins(path):
    pins = json.loads(path.read_text())["pins"]
    if not isinstance(pins, list) or not pins:
        raise ValueError("no package pins")
    versions = {}
    for pin in pins:
        identity = pin["identity"]
        state = pin["state"]
        if not isinstance(state, dict):
            raise ValueError("invalid package state")
        revision = state["revision"]
        if not all(isinstance(text, str) and text.strip() for text in (identity, revision)):
            raise ValueError("missing package identity or revision")
        if identity in versions:
            raise ValueError("duplicate package identity")
        versions[identity] = (state.get("version"), revision)
    return versions


def report(message):
    print(message, flush=True)
    if summary := os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(summary, "a") as file:
            print(f"- {message}", file=file)


def resolve(timeout=360):
    expected = read_pins(PINS)
    logs = Path("fastlane/logs")
    logs.mkdir(parents=True, exist_ok=True)
    command = [
        "xcodebuild", "-resolvePackageDependencies",
        "-project", str(PROJECT), "-scheme", "tv-maniac", "-configuration", "Release",
        "-derivedDataPath", str(Path.cwd() / "derived_data"),
        "-clonedSourcePackagesDirPath", str(PACKAGES.absolute()), "-scmProvider", "system",
    ]
    for attempt in (1, 2):
        RESOLVED.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(PINS, RESOLVED)
        log = logs / f"swift-packages-{attempt}.log"
        start = time.monotonic()
        print(f"Resolving Swift packages (attempt {attempt}/2, limit {timeout}s)", flush=True)
        with log.open("w") as output:
            process = subprocess.Popen(command, stdout=output, stderr=subprocess.STDOUT,
                                       start_new_session=True)
            try:
                status = process.wait(timeout=timeout)
                result = f"exit {status}"
            except subprocess.TimeoutExpired:
                result = "timed out"
                # Git and the artifact download helpers must stop before the retry.
                stop(process)
                status = 124
            except BaseException:
                stop(process)
                raise
        if status == 0:
            try:
                pins = read_pins(RESOLVED)
            except (OSError, KeyError, TypeError, ValueError):
                result = "missing or invalid Package.resolved"
                status = 1
        elapsed = round(time.monotonic() - start, 1)
        print(log.read_text(errors="replace"), flush=True)
        report(f"Swift packages, attempt {attempt}: {result} in {elapsed}s")
        if status == 0:
            # Xcode replaces a pin that does not meet the requirements of the packages.
            changed = sorted(name for name in pins.keys() | expected.keys() if pins.get(name) != expected.get(name))
            if changed:
                report(f"Swift packages differ from the committed pins: {', '.join(changed)}")
                print(f"::error::Update {PINS} so that it matches the packages of the app.")
                return 1
            report(f"All {len(pins)} Swift packages match the committed pins")
            return 0
        if attempt == 1:
            print("::warning::Retrying Swift package resolution with a clean checkout")
            if PACKAGES.exists():
                shutil.rmtree(PACKAGES)
            command.append("-disablePackageRepositoryCache")
    print("::error::Swift package resolution failed twice. See the build logs.")
    return status


if __name__ == "__main__":
    signal.signal(signal.SIGTERM, signal.default_int_handler)
    sys.exit(resolve())
