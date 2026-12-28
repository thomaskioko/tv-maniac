import gzip
import hashlib
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("bazel-build-data.py")


DISK_CACHE_RUNNER = {"name": "disk cache hit", "execKind": "Remote"}
INTERNAL_RUNNER = {"name": "internal"}
SANDBOX_RUNNER = {"name": "darwin-sandbox", "execKind": "Local"}
LOCAL_RUNNER = {"name": "local", "execKind": "Local"}
WORKER_RUNNER = {"name": "worker", "execKind": "Worker"}


def metrics_event(critical_path, executed, disk_hits, other_runners=(), timing=None):
    runners = [{"name": "total", "count": executed}, {**DISK_CACHE_RUNNER, "count": disk_hits}]
    runners += [{**runner, "count": count} for runner, count in other_runners]
    timing_metrics = {"wallTimeInMs": "90000", "analysisPhaseTimeInMs": "40084"} if timing is None else timing
    return {
        "id": {"buildMetrics": {}},
        "buildMetrics": {
            "actionSummary": {"actionsCreated": "4000", "actionsExecuted": str(executed), "runnerCount": runners},
            "timingMetrics": {**timing_metrics, "criticalPathTime": critical_path},
        },
    }


def values(result):
    return dict(line.split(",") for line in result.stdout.splitlines())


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
                "app/ran-actions,0",
                "app/wall-time,90.0",
                "app/analysis-time,40.1",
                "app/execution-time,0",
                "frameworks/critical-path,3.0",
                "frameworks/actions,10",
                "frameworks/disk-cache-hits,0",
                "frameworks/ran-actions,0",
                "frameworks/wall-time,90.0",
                "frameworks/analysis-time,40.1",
                "frameworks/execution-time,0",
                "disk-cache/restored,1",
            ],
        )

    def test_summary_omits_cache_keys_and_preserves_csv(self):
        self.write("build.json", metrics_event("12.3s", 9, 6, [(WORKER_RUNNER, 3)]))
        self.write("test.json", metrics_event("1s", 2, 1))
        report = self.folder / "summary.md"
        report.write_text("Previous step\n")
        args = ("--restored-key", "private-key")
        result = run(self.folder, *args, "--summary-file", str(report))
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, run(self.folder, *args).stdout)
        text = report.read_text()
        self.assertTrue(text.startswith("Previous step"))
        self.assertIn("Bazel build took 90.0s, with 12.3s on the critical path", text)
        self.assertIn("6 disk cache hits and 3 local or worker actions", text)
        self.assertIn("Bazel test took", text)
        self.assertNotIn("private-key", text)

    def test_should_print_no_restore_given_an_empty_restored_key(self):
        self.write("app.json", metrics_event("1s", 1, 1))

        result = run(self.folder, "--restored-key", "")

        self.assertIn("disk-cache/restored,0", result.stdout.splitlines())

    def test_should_count_the_local_and_worker_actions_given_runners_of_each_kind(self):
        runners = [(INTERNAL_RUNNER, 255), (SANDBOX_RUNNER, 44), (LOCAL_RUNNER, 1), (WORKER_RUNNER, 137)]
        self.write("app.json", metrics_event("290s", 882, 445, runners))

        result = run(self.folder)

        self.assertEqual(values(result)["app/ran-actions"], "182")

    def test_should_count_no_ran_actions_given_only_cache_and_internal_runners(self):
        self.write("app.json", metrics_event("5s", 881, 626, [(INTERNAL_RUNNER, 255)]))

        result = run(self.folder)

        self.assertEqual(values(result)["app/ran-actions"], "0")

    def test_should_print_the_wall_and_analysis_time_in_seconds_given_milliseconds(self):
        self.write("packages.json", metrics_event("55s", 441, 207, timing={"wallTimeInMs": "154661", "analysisPhaseTimeInMs": "97239", "executionPhaseTimeInMs": "55123"}))

        result = run(self.folder)

        self.assertEqual(values(result)["packages/wall-time"], "154.7")
        self.assertEqual(values(result)["packages/analysis-time"], "97.2")
        self.assertEqual(values(result)["packages/execution-time"], "55.1")

    def test_should_print_zero_times_given_no_wall_or_analysis_time(self):
        self.write("app.json", metrics_event("1s", 1, 1, timing={}))

        result = run(self.folder)

        self.assertEqual(values(result)["app/wall-time"], "0")
        self.assertEqual(values(result)["app/analysis-time"], "0")

    def test_should_print_zero_times_given_no_timing_metrics(self):
        event = metrics_event("1s", 1, 1)
        del event["buildMetrics"]["timingMetrics"]
        self.write("app.json", event)

        result = run(self.folder)

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(values(result)["app/critical-path"], "0")
        self.assertEqual(values(result)["app/wall-time"], "0")
        self.assertEqual(values(result)["app/analysis-time"], "0")

    def test_should_count_only_profile_actions_with_local_resources_and_not_nested_worker_spans(self):
        self.write("build.json", metrics_event("1s", 10, 8))
        profile = self.folder / "profile.gz"

        def span(cat, name, start, duration, thread, **args):
            return {"cat": cat, "name": name, "ph": "X", "ts": start, "dur": duration, "pid": 1, "tid": thread, "args": args}

        events = [
            span("action processing", "cached", 0, 100, 1, mnemonic="KotlinNativeCompile"),
            span("action processing", "compiling", 200, 2_500_000, 1, mnemonic="KotlinNativeCompile"),
            span("action count (local)", "Resources acquired", 250, 2_000_000, 1),
            span("general information", "KotlinNativeCompile worker compiling", 300, 1_900_000, 1),
            span("action count (local)", "Resources acquired", 400, 1_000, 1),
            span("action processing", "KSP", 200, 1_250_000, 2, mnemonic="KotlinKsp"),
            span("action count (local)", "Resources acquired", 205, 1_000_000, 2),
            span("action processing", "cached Swift", 200, 1_250_000, 3, mnemonic="SwiftCompile"),
            span("action processing", "Swift module", 200, 1_250_000, 4, mnemonic="SwiftCompile", target="//ios:foo"),
            span("action count (local)", "Resources acquired", 205, 1_000_000, 4),
            span("critical path component", "action 'Swift module'", 300, 900_000, 0),
        ]
        with gzip.open(profile, "wt") as handle:
            json.dump({"traceEvents": events}, handle)

        actions = self.folder / "actions.csv"
        result = run(self.folder, "--profile", str(profile), "--actions-output", str(actions))

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(values(result)["build/KotlinNativeCompile/executed-count"], "1")
        self.assertEqual(values(result)["build/KotlinNativeCompile/action-seconds"], "2.5")
        self.assertEqual(values(result)["build/KotlinKsp/executed-count"], "1")
        self.assertEqual(values(result)["build/KotlinKsp/action-seconds"], "1.2")
        self.assertEqual(values(result)["build/SwiftCompile/executed-count"], "1")
        self.assertEqual(values(result)["build/SwiftCompile/critical-path-action-seconds"], "0.9")
        self.assertIn("//ios:foo", actions.read_text())
        self.assertNotIn("cached Swift", actions.read_text())

    def test_should_omit_profile_metrics_without_a_profile(self):
        self.write("build.json", metrics_event("1s", 10, 8))
        result = run(self.folder)
        self.assertNotIn("build/KotlinNativeCompile/executed-count", values(result))

    def test_should_write_header_hashes_and_restored_cache_key_in_metadata(self):
        self.write("build.json", metrics_event("1s", 10, 8))
        headers = self.folder / "frameworks"
        header = headers / "TvManiac.framework" / "Headers" / "TvManiac.h"
        header.parent.mkdir(parents=True)
        header.write_bytes(b"header")
        metadata = self.folder / "metadata.json"

        result = run(self.folder, "--headers-dir", str(headers), "--metadata-output", str(metadata), "--restored-key", "base")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(json.loads(metadata.read_text()), {
            "restoredCacheKey": "base",
            "frameworkHeaderSha256": {"TvManiac.framework/Headers/TvManiac.h": hashlib.sha256(b"header").hexdigest()},
        })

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
