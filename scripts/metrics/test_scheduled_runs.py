import importlib.util
import tempfile
import unittest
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


if __name__ == "__main__":
    unittest.main()
