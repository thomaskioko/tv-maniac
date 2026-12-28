import importlib.util
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch


def load_script(name):
    spec = importlib.util.spec_from_file_location(name, Path(__file__).with_name(name + ".py"))
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


benchmark = load_script("benchmark-apk")
trial = load_script("check-profile-trial")
BADGING = """package: name='com.thomaskioko.tvmaniac.benchmark' compileSdkVersion='37'
sdkVersion:'29'
targetSdkVersion:'37'
uses-permission: name='android.permission.QUERY_ALL_PACKAGES'
native-code: 'x86_64'
"""


class BenchmarkTest(unittest.TestCase):
    def test_should_count_task_outcomes_given_cached_tasks(self):
        log = "> Task :compileKotlin FROM-CACHE\n> Task :packageApk\nBUILD SUCCESSFUL\n"
        self.assertEqual(benchmark.gradle_values(log), {"gradleTasks": 2, "gradleFromCache": 1})
        with self.assertRaises(ValueError):
            benchmark.gradle_values("")

    def test_should_separate_cache_hits_given_bazel_actions(self):
        metrics = {"actionSummary": {"runnerCount": [
            {"name": "disk cache hit", "count": 7}, {"name": "sandbox", "execKind": "Local", "count": 12},
        ]}, "timingMetrics": {"criticalPathTime": "1.7s"}}
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "events.json"
            path.write_text(json.dumps({"buildMetrics": metrics}))
            self.assertEqual(benchmark.bazel_values(path), {"cacheHits": 7, "actions": 12, "criticalPathSeconds": 1.7})

    def test_should_reject_an_apk_given_different_native_libraries_or_permissions(self):
        self.assertIn("QUERY_ALL_PACKAGES", benchmark.check_apk(BADGING))
        for invalid in ("x86_64", "QUERY_ALL_PACKAGES", "targetSdkVersion", "tvmaniac"):
            with self.assertRaises(ValueError):
                benchmark.check_apk(BADGING.replace(invalid, "other"))

    @patch.dict(os.environ, GITHUB_SHA="abc", GITHUB_RUN_ID="42", GITHUB_RUN_ATTEMPT="2")
    def test_should_reject_old_measurements_given_a_retry(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(benchmark, "DIRECTORY", Path(directory)):
            path = Path(directory) / "gradle.json"
            row = {"commit": "abc", "metadata": benchmark.identity("gradle")}
            path.write_text(json.dumps(row))
            self.assertEqual(list(benchmark.measurements()), [row])
            row["metadata"]["attempt"] = 1
            path.write_text(json.dumps(row))
            with self.assertRaises(ValueError):
                list(benchmark.measurements())

    @patch.dict(os.environ, GITHUB_REF="refs/heads/ci/trial", GITHUB_EVENT_NAME="workflow_dispatch")
    def test_should_block_metrics_writes_given_a_branch_dispatch(self):
        with self.assertRaises(ValueError):
            benchmark.record()


class ProfileTrialTest(unittest.TestCase):
    def test_should_detect_missing_journeys_given_fresh_reports(self):
        with tempfile.TemporaryDirectory() as directory:
            report = Path(directory) / "TEST-trial.xml"
            cases = [f'<testcase classname="app.BaselineProfileGenerator" name="{method}"/>' for method in trial.TESTS]
            report.write_text("<testsuite>" + "".join(cases) + "</testsuite>")
            trial.check_tests(Path(directory), 0)
            with self.assertRaises(ValueError):
                trial.check_tests(Path(directory), report.stat().st_mtime_ns)
            report.write_text("<testsuite>" + cases[0] + "</testsuite>")
            with self.assertRaises(ValueError):
                trial.check_tests(Path(directory), 0)

    def test_should_reject_empty_or_stale_profiles_given_a_previous_run(self):
        with tempfile.TemporaryDirectory() as directory:
            profile = Path(directory) / "baseline-prof.txt"
            profile.write_text("# no rules\n")
            with self.assertRaisesRegex(ValueError, "Empty"):
                trial.report_profile(profile, 0)
            with self.assertRaisesRegex(ValueError, "Stale"):
                trial.report_profile(profile, profile.stat().st_mtime_ns)

    def test_should_count_engine_losses_given_distinct_ktor_rules(self):
        entries = trial.rules("HSPLio/ktor/client/engine/okhttp/OkHttp;\nLio/ktor/Other;\nLio/ktor/Other;\n")
        counts = trial.package_counts(entries)
        self.assertEqual(counts["Ktor"], 2)
        self.assertEqual(counts["Ktor OkHttp engine"], 1)
        self.assertEqual(counts["OkHttp"], 0)
