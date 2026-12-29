import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

from ios_ui_results import summarize


def case(name, *runs):
    node = {"nodeType": "Test Case", "nodeIdentifier": name, "result": runs[-1], "durationInSeconds": 3}
    if len(runs) > 1:
        node["children"] = [
            {"nodeType": "Repetition", "result": result, "durationInSeconds": seconds}
            for result, seconds in zip(runs, [4, 2])
        ]
    return node


class ResultsTest(unittest.TestCase):
    def test_counts_each_attempt_once_and_names_failures(self):
        suite = {"nodeType": "Test Suite", "children": [
            case("Launch", "Passed"),
            case("Search", "Failed", "Passed"),
            case("Track", "Failed", "Failed"),
        ]}
        report = summarize([suite])
        self.assertIn("| 3 | 2 | 1 | 1 | 4.0 s | 15.0 s |", report)
        self.assertIn("Recovered `Search`", report)
        self.assertIn("Failed `Track`", report)

    def test_does_not_count_failure_messages_as_retries(self):
        failed = case("Launch", "Failed")
        failed["children"] = [{"nodeType": "Failure Message"}]
        self.assertIn("| 1 | 0 | 0 | 1 | 0.0 s | 3.0 s |", summarize([failed]))

    def test_reports_extra_attempts_for_the_simulator_log_step(self):
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory) / "output"
            summarize([case("Launch", "Passed")], output)
            summarize([case("Launch", "Failed", "Passed")], output)
            self.assertEqual(output.read_text().splitlines(), ["retries=0", "retries=1"])

    def test_bazel_keeps_diagnostics_after_a_successful_retry(self):
        hook = Path(__file__).with_name("keep-failed-ui-test.sh")
        for attempts in [("Passed",), ("Failed", "Passed"), ("Failed", "Failed")]:
            with self.subTest(attempts=attempts), tempfile.TemporaryDirectory() as directory:
                output = Path(directory)
                bundle = output / "tests.xcresult"
                bundle.mkdir()
                report = {"testNodes": [case("Launch", *attempts)]}
                xcrun = output / "xcrun"
                xcrun.write_text('#!/bin/sh\nif [ "$1" = xcresulttool ]; then echo "$REPORT"; else echo log; fi\n')
                xcrun.chmod(0o755)
                subprocess.run(["bash", str(hook)], check=True, env={
                    "PATH": directory + os.pathsep + os.environ["PATH"],
                    "TEST_UNDECLARED_OUTPUTS_DIR": directory,
                    "TEST_XCRESULT_BUNDLE_PATH": str(bundle),
                    "TEST_EXIT_CODE": "0" if attempts[-1] == "Passed" else "65",
                    "SIMULATOR_UDID": "stub",
                    "REPORT": json.dumps(report),
                })
                self.assertEqual(json.loads((output / "tests.json").read_text()), report)
                self.assertEqual(bundle.exists(), "Failed" in attempts)
                self.assertEqual((output / "simulator.log").exists(), "Failed" in attempts)

    def test_rejects_empty_runs(self):
        with self.assertRaises(ValueError):
            summarize([{"nodeType": "Test Suite", "children": []}])


if __name__ == "__main__":
    unittest.main()
