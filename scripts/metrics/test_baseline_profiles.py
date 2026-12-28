import importlib.util
import tempfile
import unittest
from pathlib import Path
from unittest.mock import Mock

spec = importlib.util.spec_from_file_location("baseline_profiles", Path(__file__).with_name("baseline-profiles.py"))
profiles = importlib.util.module_from_spec(spec)
spec.loader.exec_module(profiles)


def job(name="Generate Baseline Profiles", check="success"):
    def step(label, start, end, result="success"):
        return dict(name=label, started_at=f"2026-12-27T10:00:{start:02}Z",
                    completed_at=f"2026-12-27T10:00:{end:02}Z", conclusion=result)
    return {
        "name": name, "id": 31, "head_sha": "sha", "html_url": "url", "labels": ["ubuntu-latest"],
        "conclusion": "failure", "status": "completed", "created_at": "2026-12-27T09:59:50Z",
        "started_at": "2026-12-27T10:00:00Z", "completed_at": "2026-12-27T10:00:55Z",
        "steps": [
            step("Build app and benchmark", 2, 12),
            step("Generate Baseline Profile", 15, 45),
            step("Check the profile size", 46, 46, check),
            step("Open a pull request with the new profile", 49, 51, "failure"),
        ],
    }


class BaselineProfilesTest(unittest.TestCase):
    def test_should_separate_cache_transfer_and_preparation_given_a_restored_build(self):
        build = job("bazel-baseline-profile-benchmark-apk")
        build["steps"][0]["name"] = "Restore the benchmark build cache"
        build["steps"][1]["name"] = "Build benchmark APK"
        seed = job("Prepare the bazel benchmark cache")
        seed["conclusion"] = "success"
        seed["steps"][0]["name"] = "Save the benchmark build cache"
        api = Mock(return_value={"total_count": 2, "jobs": [seed, build]})
        with tempfile.TemporaryDirectory() as folder:
            rows = profiles.attempt_jobs(api, Path(folder), 1, 1)
        self.assertEqual(len(rows), 1)
        self.assertEqual((rows[0]["restoreSeconds"], rows[0]["buildSeconds"]), (10, 30))
        self.assertEqual((rows[0]["seedJobSeconds"], rows[0]["saveSeconds"]), (55, 10))

    def test_should_keep_the_generation_time_given_a_failed_pull_request(self):
        row = profiles.measure(job())
        self.assertEqual((row["buildSeconds"], row["generationSeconds"], row["throughCheckSeconds"]), (10, 30, 44))
        self.assertEqual((row["jobSeconds"], row["queuedSeconds"]), (55, 10))
        self.assertEqual((row["openPr"], row["status"]), ("failure", "failure"))
        self.assertEqual(row["failedStep"], "Open a pull request with the new profile")

    def test_should_exclude_the_full_time_given_a_failed_size_check(self):
        self.assertIsNone(profiles.measure(job(check="failure"))["throughCheckSeconds"])

    def test_should_require_the_benchmark_step_for_a_benchmark_apk(self):
        benchmark = job("bazel-baseline-profile-benchmark-apk")
        self.assertIsNone(profiles.measure(benchmark)["buildSeconds"])
        benchmark["steps"][0]["name"] = "Build benchmark APK"
        self.assertEqual(profiles.measure(benchmark)["buildSeconds"], 10)

    def test_should_read_each_main_run_once_given_several_jobs_and_attempts(self):
        first = dict(runId=1, headBranch="main", event="schedule", attempt=1)
        last = {**first, "attempt": 3}
        jobs = [{"attempts": [last, first]}, {"attempts": [last, {**first, "headBranch": "topic", "runId": 2}]}]
        self.assertEqual(list(profiles.selected_runs({"jobs": jobs})), [last])

    def test_should_cache_finished_attempts_and_refetch_unfinished_jobs(self):
        api = Mock(side_effect=[
            {"total_count": 2, "jobs": [job(), job("Post Report")]},
            {"total_count": 1, "jobs": [{**job(), "status": "in_progress", "conclusion": None, "completed_at": None}]},
            {"total_count": 1, "jobs": [job()]},
        ])
        runs = [dict(runId=11, attempt=2, event="schedule", headBranch="main")]
        with tempfile.TemporaryDirectory() as temp:
            first, second = profiles.collect(api, runs, Path(temp), [])["jobs"]
            self.assertEqual((first["attempt"], second["attempt"]), (1, 2))
            self.assertIsNone(second["jobSeconds"])
            rows = profiles.collect(api, runs, Path(temp), [])["jobs"]
            self.assertEqual(rows[1]["jobSeconds"], 55)
            self.assertEqual(api.call_count, 3)
            self.assertIn("attempts/2/jobs", api.call_args.args[0])

    def test_should_refresh_metrics_from_the_same_attempt_and_commit_given_cached_times(self):
        api = Mock(return_value={"total_count": 1, "jobs": [job()]})
        runs = [dict(runId=11, attempt=1, event="schedule", headBranch="main")]
        key = dict(runId="11", attempt="1", scope="profiles", tool="gradle", inputs={"cache": "cold"})
        record = dict(commit="sha", metadata=key, values={"baselineRules": 42, "unknown": 2})
        with tempfile.TemporaryDirectory() as temp:
            rows = profiles.collect(api, runs, Path(temp), [{**record, "commit": "different"}])["jobs"]
            self.assertEqual(rows[0]["values"], {})
            rows = profiles.collect(api, runs, Path(temp), [record])["jobs"]
            self.assertEqual(rows[0]["values"], {"baselineRules": 42})
            self.assertEqual(rows[0]["inputs"], {"cache": "cold"})
            self.assertEqual(api.call_count, 1)
