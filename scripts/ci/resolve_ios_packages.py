"""Resolve Swift packages before signing, with one clean retry on CI."""
from contextlib import suppress
import os
from pathlib import Path
import shutil
import signal
import subprocess
import sys
import time


PROJECT = Path("ios/tv-maniac.xcodeproj")
PACKAGES = Path("ios/SourcePackages")
RESOLVED = PROJECT / "project.xcworkspace/xcshareddata/swiftpm/Package.resolved"


def stop(process):
    with suppress(ProcessLookupError):
        os.killpg(process.pid, signal.SIGKILL)
    process.wait()


def resolve(timeout=360):
    logs = Path("fastlane/logs")
    logs.mkdir(parents=True, exist_ok=True)
    command = [
        "xcodebuild", "-resolvePackageDependencies",
        "-project", str(PROJECT), "-scheme", "tv-maniac", "-configuration", "Release",
        "-derivedDataPath", str(Path.cwd() / "derived_data"),
        "-clonedSourcePackagesDirPath", str(PACKAGES.absolute()), "-scmProvider", "system",
    ]
    for attempt in (1, 2):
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
        if status == 0 and not RESOLVED.is_file():
            result = "missing Package.resolved"
            status = 1
        elapsed = round(time.monotonic() - start, 1)
        print(log.read_text(errors="replace"), flush=True)
        message = f"Swift packages, attempt {attempt}: {result} in {elapsed}s"
        print(message, flush=True)
        if summary := os.environ.get("GITHUB_STEP_SUMMARY"):
            with open(summary, "a") as file:
                print(f"- {message}", file=file)
        if status == 0:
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
