import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("bazel-build-data.py")


def metrics_event(critical_path, executed, disk_hits):
    runners = [{"name": "total", "count": executed}, {"name": "disk cache hit", "count": disk_hits, "execKind": "Remote"}]
    return {
        "id": {"buildMetrics": {}},
        "buildMetrics": {
            "actionSummary": {"actionsCreated": "4000", "actionsExecuted": str(executed), "runnerCount": runners},
            "timingMetrics": {"wallTimeInMs": "90000", "criticalPathTime": critical_path},
        },
    }


def run(folder, *args):
    return subprocess.run([sys.executable, str(SCRIPT), str(folder), *args], capture_output=True, text=True)


class BazelBuildDataTest(unittest.TestCase):
    def setUp(self):
        self.folder = Path(tempfile.mkdtemp())

    def write(self, name, *events):
        (self.folder / name).write_text("\n".join(json.dumps(event) for event in events) + "\n")

    def test_should_print_the_values_of_each_step_given_one_file_for_each_step(self):
        self.write("app.json", {"id": {"started": {}}, "started": {"command": "build"}}, metrics_event("12.345s", 959, 900))
        self.write("frameworks.json", metrics_event("3s", 10, 0))

        result = run(self.folder, "--restored-key", "bazel-disk-ios-abc")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(
            result.stdout.splitlines(),
            [
                "app/critical-path,12.3",
                "app/actions,959",
                "app/disk-cache-hits,900",
                "frameworks/critical-path,3.0",
                "frameworks/actions,10",
                "frameworks/disk-cache-hits,0",
                "disk-cache/restored,1",
            ],
        )

    def test_should_print_no_restore_given_an_empty_restored_key(self):
        self.write("app.json", metrics_event("1s", 1, 1))

        result = run(self.folder, "--restored-key", "")

        self.assertIn("disk-cache/restored,0", result.stdout.splitlines())

    def test_should_fail_given_a_file_without_build_metrics(self):
        self.write("app.json", {"id": {"started": {}}, "started": {"command": "build"}})

        result = run(self.folder)

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("has no buildMetrics event", result.stderr)

    def test_should_fail_given_no_build_event_files(self):
        result = run(self.folder)

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("No build event files", result.stderr)


if __name__ == "__main__":
    unittest.main()
