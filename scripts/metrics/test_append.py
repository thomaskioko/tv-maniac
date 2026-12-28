import csv
import json
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("append.py")
FILE = "size/ios-framework.json"
REJECT_ONCE_HOOK = r"""#!/bin/sh
[ -e injected ] && exit 0
touch injected
other=$(mktemp -d)
env -u GIT_QUARANTINE_PATH -u GIT_OBJECT_DIRECTORY -u GIT_ALTERNATE_OBJECT_DIRECTORIES -u GIT_DIR sh -c '
  git clone -q "$1" "$2" -b metrics && cd "$2" && mkdir -p build-times &&
  echo "[{\"commit\":\"profile\"}]" > build-times/gradle-profiler.json && git add build-times/gradle-profiler.json &&
  git -c user.name=other -c user.email=other@example.com commit -q -m other && git push -q origin metrics
' sh "$PWD" "$other"
exit 0
"""


def git(cwd, *args):
    return subprocess.run(["git", "-C", str(cwd), *args], check=True, capture_output=True, text=True).stdout.strip()


class AppendTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        root = Path(folder.name)
        self.bare = root / "origin.git"
        self.work = root / "work"
        subprocess.run(["git", "init", "-q", "--bare", "-b", "main", str(self.bare)], check=True)
        subprocess.run(["git", "init", "-q", "-b", "main", str(self.work)], check=True)
        git(self.work, "remote", "add", "origin", str(self.bare))
        git(self.work, "-c", "user.name=t", "-c", "user.email=t@example.com", "commit", "-q", "--allow-empty", "-m", "start")

    def append(self, *args, lines="", check=True):
        return subprocess.run(
            [sys.executable, str(SCRIPT), *args], cwd=self.work, input=lines, check=check, capture_output=True, text=True
        )

    def sheet_file(self):
        sheet = self.work / "sheet.csv"
        runs = [("2026-11-02T04:30:00Z", "sha2", 210), ("2026-11-01T04:30:00Z", "sha1", 110)]
        with sheet.open("w", newline="") as handle:
            writer = csv.writer(handle, quoting=csv.QUOTE_ALL)
            for date, commit, base in runs:
                for index, metric in enumerate(["section/__text", "section/__data", "bridge/symbols"]):
                    writer.writerow([date, commit, "schedule", metric, base + index])
        return sheet

    def remote_branches(self):
        return git(self.bare, "branch", "--list", "metrics")

    def record(self, event, commit, lines):
        self.append(FILE, "--event", event, "--commit", commit, lines=lines)

    def branch_file(self, name=FILE):
        return json.loads(git(self.bare, "show", f"metrics:{name}"))

    def test_should_create_the_branch_with_one_commit_given_no_metrics_branch(self):
        self.record("schedule", "abc123", "section/__text,100\nbridge/symbols,5.5\n")

        self.assertEqual(git(self.bare, "rev-list", "--count", "metrics"), "1")
        self.assertEqual(git(self.bare, "ls-tree", "-r", "--name-only", "metrics"), FILE)
        self.assertEqual(git(self.bare, "log", "-1", "--format=%an <%ae>", "metrics"),
                         "github-actions[bot] <41898282+github-actions[bot]@users.noreply.github.com>")
        [entry] = self.branch_file()
        self.assertRegex(entry["date"], r"^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ$")
        self.assertEqual(entry["commit"], "abc123")
        self.assertEqual(entry["event"], "schedule")
        self.assertEqual(entry["values"], {"section/__text": 100, "bridge/symbols": 5.5})
        self.assertIsInstance(entry["values"]["section/__text"], int)
        text = git(self.bare, "show", f"metrics:{FILE}")
        self.assertTrue(re.match(r'^\[\n  \{\n    "date"', text))

    def test_should_keep_optional_metadata_separate_from_numeric_values(self):
        metadata = self.work / "metadata.json"
        metadata.write_text(json.dumps({"restoredCacheKey": "baseline", "frameworkHeaderSha256": {"TvManiac.h": "abc"}}))
        self.append(FILE, "--event", "push", "--commit", "sha", "--metadata-json", str(metadata), lines="build/wall-time,12.5\n")
        [entry] = self.branch_file()
        self.assertEqual(entry["values"], {"build/wall-time": 12.5})
        self.assertEqual(entry["metadata"], json.loads(metadata.read_text()))

    def test_should_record_each_profile_build_only_once_per_attempt_scope_and_tool(self):
        path = "performance/baseline-profile-builds.json"
        metadata = self.work / "metadata.json"
        key = {"runId": 1, "attempt": 1, "scope": "profiles", "tool": "gradle"}
        for change in ({}, {"runId": "1"}, {"attempt": 2}, {"scope": "benchmarkApk"}, {"tool": "bazel"}, {"runId": 2}):
            metadata.write_text(json.dumps({**key, **change}))
            self.append(path, "--event", "schedule", "--commit", "sha", "--metadata-json", str(metadata), lines="apkBytes,200\n")
        self.assertEqual(len(self.branch_file(path)), 5)
        self.assertEqual(git(self.bare, "rev-list", "--count", "metrics"), "5")

    def test_should_add_the_entry_after_the_existing_ones_given_an_existing_file(self):
        self.record("schedule", "first", "section/__text,100\n")
        self.record("workflow_dispatch", "second", "section/__text,120\n")

        self.assertEqual(git(self.bare, "rev-list", "--count", "metrics"), "2")
        self.assertEqual([entry["commit"] for entry in self.branch_file()], ["first", "second"])

    def test_should_fetch_rebase_and_push_again_given_a_rejected_push(self):
        self.record("schedule", "first", "section/__text,100\n")
        hook = self.bare / "hooks" / "pre-receive"
        hook.write_text(REJECT_ONCE_HOOK)
        hook.chmod(0o755)

        self.record("schedule", "second", "section/__text,120\n")
        self.append("size/ios-modules.json", "--event", "schedule", "--commit", "second", lines="module/CoreKit,25\n")

        self.assertTrue((self.bare / "injected").exists())
        self.assertEqual(git(self.bare, "rev-list", "--count", "metrics"), "4")
        self.assertEqual([entry["commit"] for entry in self.branch_file()], ["first", "second"])
        self.assertEqual(self.branch_file("size/ios-modules.json")[0]["commit"], "second")
        self.assertEqual(self.branch_file("build-times/gradle-profiler.json"), [{"commit": "profile"}])

    def test_should_write_the_sheet_runs_before_the_existing_entries_given_a_sheet_import(self):
        self.record("schedule", "existing", "section/__text,300\n")
        sheet = self.sheet_file()

        self.append(FILE, "--import-sheet-csv", str(sheet))

        entries = self.branch_file()
        self.assertEqual([entry["commit"] for entry in entries], ["sha1", "sha2", "existing"])
        self.assertEqual(entries[0]["date"], "2026-11-01T04:30:00Z")
        self.assertEqual(entries[0]["event"], "schedule")
        self.assertEqual(entries[0]["values"], {"section/__text": 110, "section/__data": 111, "bridge/symbols": 112})
        self.assertEqual(entries[1]["values"], {"section/__text": 210, "section/__data": 211, "bridge/symbols": 212})

    def test_should_push_nothing_given_a_value_that_is_not_a_finite_number(self):
        for value in ["nan", "inf", "-inf", "1e999"]:
            with self.subTest(value=value):
                result = self.append(FILE, "--event", "schedule", "--commit", "abc", lines=f"framework,{value}\n", check=False)

                self.assertNotEqual(result.returncode, 0)
                self.assertEqual(self.remote_branches(), "")

    def test_should_push_nothing_given_no_metric_lines(self):
        result = self.append(FILE, "--event", "schedule", "--commit", "abc", lines="", check=False)

        self.assertNotEqual(result.returncode, 0)
        self.assertEqual(self.remote_branches(), "")

    def test_should_add_no_commit_given_a_sheet_import_that_was_already_made(self):
        sheet = self.sheet_file()
        self.append(FILE, "--import-sheet-csv", str(sheet))
        commits = git(self.bare, "rev-list", "--count", "metrics")

        self.append(FILE, "--import-sheet-csv", str(sheet))

        self.assertEqual(git(self.bare, "rev-list", "--count", "metrics"), commits)
        self.assertEqual([entry["commit"] for entry in self.branch_file()], ["sha1", "sha2"])


if __name__ == "__main__":
    unittest.main()
