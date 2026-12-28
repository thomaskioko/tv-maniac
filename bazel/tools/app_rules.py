"""Find the rules and generators using the same override and checksum as Bazel."""

import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def rules_root():
    # Generation must also work before the Maven and Swift locks have been updated.
    location = subprocess.check_output(
        ["bazel", "query", "--noshow_progress", "--lockfile_mode=off", "--output=location",
         "@app_bazel_rules//bazel:BUILD.bazel"],
        cwd=ROOT,
        text=True,
    ).strip()
    match = re.fullmatch(r"(.+)/bazel/BUILD\.bazel:\d+:\d+:.*", location)
    if not match:
        sys.exit(f"Cannot locate @app_bazel_rules from Bazel output {location!r}")
    return Path(match.group(1)).resolve()


def run_generator(name):
    script = rules_root() / "bazel/tools" / name
    os.execv(sys.executable, [sys.executable, str(script), "--root", str(ROOT), *sys.argv[1:]])


if __name__ == "__main__":
    print(rules_root())
