import importlib.util
import json
import os
import subprocess
import tempfile
import unittest
from unittest import mock
from pathlib import Path

spec = importlib.util.spec_from_file_location("scheduled_runs", Path(__file__).with_name("scheduled-runs.py"))
scheduled_runs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(scheduled_runs)

NIGHTLY = """name: Nightly Tests

on:
  schedule:
    - cron: '30 1 * * *' # every night
  workflow_dispatch:
"""
WEEKLY = """name: 'Weekly Build'
on:
    schedule:
        -   cron: "0 1 * * 1"
"""
PUSH_ONLY = """name: build
on:
  push:
    branches: [ main ]
"""


class ScheduledRunsTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        folder = Path(self.directory.name)
        (folder / "nightly.yml").write_text(NIGHTLY)
        (folder / "weekly.yml").write_text(WEEKLY)
        (folder / "ci.yml").write_text(PUSH_ONLY)

    def tearDown(self):
        self.directory.cleanup()

    def test_should_list_only_scheduled_workflows_given_a_push_only_workflow(self):
        workflows = scheduled_runs.scheduled_workflows(self.directory.name)
        self.assertEqual(
            [(w["name"], w["file"], w["cron"]) for w in workflows],
            [("Nightly Tests", "nightly.yml", "30 1 * * *"), ("Weekly Build", "weekly.yml", "0 1 * * 1")],
        )

    def test_should_record_the_last_run_given_one_workflow_never_ran(self):
        runs = {"nightly.yml": {"conclusion": "failure", "createdAt": "2026-12-09T01:30:00Z", "url": "https://example.com/1"}}
        data = scheduled_runs.collect(self.directory.name, last_run=runs.get)
        nightly, weekly = data["workflows"]
        self.assertEqual((nightly["conclusion"], nightly["date"], nightly["url"]), ("failure", "2026-12-09T01:30:00Z", "https://example.com/1"))
        self.assertEqual((weekly["conclusion"], weekly["date"], weekly["url"]), (None, None, None))
        self.assertIn("generated", data)

    def test_should_take_a_manual_run_given_it_is_newer_than_the_last_scheduled_run(self):
        runs = [
            {"event": "push", "conclusion": "success", "createdAt": "2026-12-11T09:00:00Z", "url": "https://example.com/3"},
            {"event": "workflow_dispatch", "conclusion": "success", "createdAt": "2026-12-10T15:57:06Z", "url": "https://example.com/2"},
            {"event": "schedule", "conclusion": "failure", "createdAt": "2026-12-06T08:01:56Z", "url": "https://example.com/1"},
        ]
        self.assertEqual(scheduled_runs.latest_main_run(runs)["url"], "https://example.com/2")

    def test_should_skip_the_running_site_build_given_it_is_the_newest_manual_run(self):
        runs = [
            {"databaseId": 7, "event": "workflow_dispatch", "conclusion": "", "createdAt": "2026-12-19T05:30:00Z", "url": "https://example.com/7"},
            {"databaseId": 6, "event": "schedule", "conclusion": "success", "createdAt": "2026-12-18T05:30:00Z", "url": "https://example.com/6"},
        ]
        self.assertEqual(scheduled_runs.latest_main_run(runs, current_run_id="7")["url"], "https://example.com/6")

    def test_should_ask_each_event_and_skip_the_running_build_given_a_running_site_build(self):
        runs = {
            "schedule": [{"databaseId": 9, "event": "schedule", "conclusion": "", "createdAt": "2026-12-19T05:30:00Z", "url": "u9"}],
            "workflow_dispatch": [{"databaseId": 8, "event": "workflow_dispatch", "conclusion": "success", "createdAt": "2026-12-18T11:00:00Z", "url": "u8"}],
        }
        calls = []

        def fake_run(command, **kwargs):
            calls.append(command)
            event = command[command.index("--event") + 1]
            return subprocess.CompletedProcess(command, 0, stdout=json.dumps(runs[event]))

        with mock.patch.object(scheduled_runs.subprocess, "run", fake_run), mock.patch.dict(os.environ, {"GITHUB_RUN_ID": "9"}):
            run = scheduled_runs.last_scheduled_run("metrics-site.yml")
        self.assertEqual(run["url"], "u8")
        self.assertTrue(all("databaseId" in command[command.index("--json") + 1] for command in calls))

    def test_should_return_nothing_given_no_scheduled_or_manual_run(self):
        self.assertIsNone(scheduled_runs.latest_main_run([{"event": "push", "conclusion": "success", "createdAt": "x", "url": "y"}]))


if __name__ == "__main__":
    unittest.main()
