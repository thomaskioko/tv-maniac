import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("compare_native", Path(__file__).with_name("compare-bazel-native-caches.py"))
native = importlib.util.module_from_spec(spec)
spec.loader.exec_module(native)

BASELINE = "1" * 40
CANDIDATE = "2" * 40


class CompareNativeCachesTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)

    def run_fixture(self, mode, repetition, *, wall_time, headers=None, seed_mode=None, cpu=4, candidate=CANDIDATE, cache_key=None, bazel_version="bazel 9.0.0"):
        path = self.root / f"bazel-benchmark-summary-native-{mode}-{repetition}"
        (path / "summary").mkdir(parents=True, exist_ok=True)
        seed = {
            "baseline": BASELINE,
            "native_caches": seed_mode or mode,
            "ksp_classpath": "full",
            "bazel_version": bazel_version,
            "xcode_version": "Xcode 27.2 Build version 123",
        }
        env = {
            **seed, "native_caches": mode, "commit": candidate, "cache_key": cache_key or f"cache-{mode}",
            "runner_cpus": str(cpu), "runner_memory_bytes": str(8 * 2**30),
        }
        for name, values in (("environment.txt", env), ("seed.env", seed)):
            (path / name).write_text("".join(f"{key}={value}\n" for key, value in values.items()))
        (path / "summary/metadata.json").write_text(json.dumps({
            "restoredCacheKey": env["cache_key"],
            "frameworkHeaderSha256": headers or {"TvManiac.framework/Headers/TvManiac.h": "same"},
        }))
        (path / "summary/metrics.csv").write_text("".join(
            f"{key},{wall_time if key == 'build/wall-time' else 0}\n" for _, key in native.METRICS
        ))

    def test_matched_medians(self):
        for rep, (on, off) in enumerate(zip((90, 80, 100), (60, 70, 80)), 1):
            self.run_fixture("true", rep, wall_time=on)
            self.run_fixture("false", rep, wall_time=off)
        result = native.compare(self.root, BASELINE, CANDIDATE, "full", 3)
        self.assertIn("| Wall time (s) | 90 [80, 100] | 70 [60, 80] | -20 (-22.2%) |", result)
        self.assertNotIn("Smoke test only", result)

    def test_missing_measurement(self):
        self.run_fixture("true", 1, wall_time=90)
        with self.assertRaises(FileNotFoundError):
            native.compare(self.root, BASELINE, CANDIDATE, "full", 1)

    def test_reject_wrong_seed_mode(self):
        self.run_fixture("true", 1, wall_time=90)
        self.run_fixture("false", 1, wall_time=70, seed_mode="true")
        with self.assertRaisesRegex(ValueError, "seed and measurement differ for native_caches"):
            native.compare(self.root, BASELINE, CANDIDATE, "full", 1)

    def test_reject_changed_candidate(self):
        self.run_fixture("true", 1, wall_time=90)
        self.run_fixture("false", 1, wall_time=70, candidate=BASELINE)
        with self.assertRaisesRegex(ValueError, "expected commit="):
            native.compare(self.root, BASELINE, CANDIDATE, "full", 1)

    def test_reject_changed_header(self):
        self.run_fixture("true", 1, wall_time=90)
        self.run_fixture("false", 1, wall_time=70, headers={"TvManiac.framework/Headers/TvManiac.h": "different"})
        with self.assertRaisesRegex(ValueError, "header hashes differ"):
            native.compare(self.root, BASELINE, CANDIDATE, "full", 1)

    def test_reject_shared_cache(self):
        self.run_fixture("true", 1, wall_time=90, cache_key="same")
        self.run_fixture("false", 1, wall_time=70, cache_key="same")
        with self.assertRaisesRegex(ValueError, "own immutable baseline cache"):
            native.compare(self.root, BASELINE, CANDIDATE, "full", 1)

    def test_reject_version_difference(self):
        self.run_fixture("true", 1, wall_time=90)
        self.run_fixture("false", 1, wall_time=70, bazel_version="bazel 8.0.0")
        with self.assertRaisesRegex(ValueError, "versions differ"):
            native.compare(self.root, BASELINE, CANDIDATE, "full", 1)

    def test_runner_warning(self):
        self.run_fixture("true", 1, wall_time=90)
        self.run_fixture("false", 1, wall_time=70, cpu=8)
        result = native.compare(self.root, BASELINE, CANDIDATE, "full", 1)
        self.assertIn("Runner CPU/memory differed", result)
        self.assertIn("Smoke test only", result)


if __name__ == "__main__":
    unittest.main()
