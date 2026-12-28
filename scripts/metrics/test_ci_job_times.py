import importlib.util
import re
import subprocess
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("ci_job_times", Path(__file__).with_name("ci-job-times.py"))
times = importlib.util.module_from_spec(spec)
spec.loader.exec_module(times)


class CiJobTimesTest(unittest.TestCase):
    def test_should_count_only_executions_given_a_retry_of_another_job(self):
        first = dict(runId=11, attempt=1, startedAt="2026-12-27T10:21:53Z", completedAt="2026-12-27T10:32:43Z",
                     conclusion="success", queuedSeconds=8)
        repeated = dict(first, attempt=2, queuedSeconds=-9946)
        rerun = dict(first, attempt=3, startedAt="2026-12-27T14:00:00Z", completedAt="2026-12-27T14:10:50Z")
        other = dict(first, runId=12)
        self.assertEqual(times.executions([first, repeated, rerun, other]), [first, rerun, other])

    def test_should_recognize_the_wait_step_given_the_current_snapshot_workflow(self):
        workflow = (Path(__file__).resolve().parents[2] / ".github/workflows/ci.yml").read_text()
        after_job_name = workflow.split(f"    {times.SNAPSHOT_JOB}:", 1)[1]
        snapshot_job = re.split(r"\n    \S", after_job_name, maxsplit=1)[0]
        self.assertRegex(snapshot_job, rf"(?m)^ +-\s*name: .*{times.BUNDLE_WAIT}$")

    def test_should_cache_the_bundle_wait_given_a_successful_push_on_main(self):
        attempt = dict(runId=42, attempt=2, event="push", headBranch="main", headSha="sha", conclusion="success",
                       startedAt="2026-12-26T22:47:14Z", completedAt="2026-12-26T23:05:08Z", durationSeconds=1074)
        jobs = [{"name": "bazel-ios-snapshot-test", "attempts": [
            attempt, dict(attempt, runId=43, event="pull_request"), dict(attempt, runId=44, conclusion="failure"),
        ]}]
        jobs.append({"name": "Nightly / ios-snapshot-test", "attempts": [dict(attempt, runId=45, event="schedule")]})
        steps = [
            dict(name="⏳ Wait for the simulator", conclusion="success",
                 started_at="2026-12-26T22:47:40Z", completed_at="2026-12-26T22:50:11Z"),
            dict(name="⏳ Wait for the snapshot test bundle", conclusion="success",
                 started_at="2026-12-26T22:50:11Z", completed_at="2026-12-26T22:59:32Z"),
        ]
        calls = []

        def api(path):
            calls.append(path)
            return {"total_count": 1, "jobs": [dict(name="bazel-ios-snapshot-test", head_sha="sha",
                                                    conclusion="success", steps=steps)]}

        with tempfile.TemporaryDirectory() as folder:
            times.collect(jobs, api, Path(folder))
            self.assertEqual((attempt["durationSeconds"], attempt.pop("bundleWaitSeconds")), (1074, 561))
            times.collect(jobs, api, Path(folder))
            self.assertEqual(attempt["bundleWaitSeconds"], 561)
            self.assertEqual(calls, ["runs/42/attempts/2/jobs?per_page=100&page=1"])

    def test_should_count_no_wait_given_a_job_that_started_after_the_build(self):
        self.assertEqual(times.bundle_wait([dict(name="📸 Run Snapshot Tests", conclusion="success")]), 0)

    def test_should_leave_the_wait_unknown_given_incomplete_steps(self):
        self.assertIsNone(times.bundle_wait([]))
        self.assertIsNone(times.bundle_wait([dict(name="Wait for the snapshot test bundle", conclusion="success")]))
        self.assertIsNone(times.bundle_wait([dict(name="Set up job", conclusion="success")]))

    def test_should_skip_unpaired_pushes_given_a_nightly_comparison(self):
        attempt = dict(runId=42, attempt=1, event="push", headBranch="main", headSha="unpaired",
                       startedAt="2026-12-27T10:21:53Z", completedAt="2026-12-27T10:32:43Z", conclusion="success")
        jobs = [{"name": "bazel-ios-snapshot-test", "attempts": [attempt]}]
        with tempfile.TemporaryDirectory() as folder:
            times.collect(jobs, self.fail, Path(folder))
        self.assertNotIn("bundleWaitSeconds", attempt)

    def test_should_retry_missing_measurements_given_an_unavailable_job(self):
        row = dict(runId=42, attempt=1, headSha="sha", durationSeconds=60)

        def unavailable(path):
            raise subprocess.CalledProcessError(1, ["gh", "api", path])

        def available(path):
            if path.endswith("page=1"):
                return {"total_count": 101, "jobs": [{"name": "another-job"}] * 100}
            steps = [dict(name="📸 Run Snapshot Tests", conclusion="success")]
            return {"total_count": 101, "jobs": [dict(name="bazel-ios-snapshot-test", head_sha="sha",
                                                      conclusion="success", steps=steps)]}

        with tempfile.TemporaryDirectory() as folder:
            self.assertIsNone(times.wait_seconds(row, unavailable, Path(folder)))
            self.assertEqual(times.wait_seconds(row, available, Path(folder)), 0)

    def test_should_add_only_the_reused_build_given_the_nightly_workflow_changed(self):
        def row(run, attempt=1, **overrides):
            return dict(dict(runId=run, attempt=attempt, event="schedule", headBranch="main", headSha="sha",
                             conclusion="success", startedAt=f"2026-12-28T0{attempt}:00:00Z",
                             completedAt=f"2026-12-28T0{attempt}:01:00Z", durationSeconds=60), **overrides)

        ui = [row(1), row(2, 2), row(3), row(4), row(5), row(6, headBranch="feature"), row(7)]
        builds = [row(1), row(2, durationSeconds=90), row(2, 3), row(3, headSha="other"),
                  row(4, conclusion="failure"), row(5), row(7)]
        jobs = [{"name": "Nightly / ios-ui-test", "attempts": ui},
                {"name": "Nightly / build-ios", "attempts": builds}]
        calls = []

        def api(path):
            calls.append(path)
            run = int(path.split("/")[1])
            steps = ["📥 Download the build products"]
            if run == 1:
                steps = ["🧱 Build iOS App"]
            if run == 5:
                steps = []
            if run == 7:
                steps.append("🧱 Build iOS App")
            return {"total_count": 1, "jobs": [dict(name="ios-ui-test", head_sha="sha", conclusion="success",
                    steps=[dict(name=name, conclusion="success") for name in steps])]}

        with tempfile.TemporaryDirectory() as folder:
            for _ in range(2):
                times.collect(jobs, api, Path(folder))
            self.assertEqual([test.get("additionalBuildSeconds") for test in ui], [0, 90, None, None, None, None, None])
            self.assertTrue(all(test["durationSeconds"] == 60 for test in ui))
            self.assertNotIn("additionalBuildSeconds", ui[5])
            self.assertEqual(calls.count("runs/2/attempts/2/jobs?per_page=100&page=1"), 1)
            self.assertEqual(calls.count("runs/5/attempts/1/jobs?per_page=100&page=1"), 2)

    def test_should_recognize_the_download_given_the_current_ui_test_workflow(self):
        workflow = (Path(__file__).resolve().parents[2] / ".github/workflows/nightly.yml").read_text()
        job = workflow.split("    ios-ui-test:", 1)[1].split("    bazel-ios-ui-test:", 1)[0]
        self.assertIn("needs: build-ios", job)
        self.assertIn(times.DOWNLOAD_PRODUCTS, job)
