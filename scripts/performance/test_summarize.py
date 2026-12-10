import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("summarize.py")
DATA = {
    "benchmarks": [
        {
            "className": "com.thomaskioko.tvmaniac.benchmark.benchmark.StartupBenchmarks",
            "name": "shouldMeasureColdStartupGivenPartialCompilation",
            "metrics": {"timeToInitialDisplayMs": {"median": 812.4, "coefficientOfVariation": 0.05, "runs": [800, 812.4, 830]}},
            "sampledMetrics": {},
        },
        {
            "className": "com.thomaskioko.tvmaniac.benchmark.benchmark.SearchBenchmark",
            "name": "shouldMeasureSearchJourneyFramesGivenPartialCompilation",
            "metrics": {},
            "sampledMetrics": {
                "frameDurationCpuMs": {"P50": 6.1, "P90": 12.25, "runs": [[6.1], [12.25]]},
                "frameOverrunMs": {"P50": -4.0, "P90": 3.5, "runs": [[-4.0], [3.5]]},
            },
        },
    ]
}


class SummarizeTest(unittest.TestCase):
    def run_script(self, *args):
        with tempfile.NamedTemporaryFile("w", suffix="-benchmarkData.json", delete=False) as handle:
            json.dump(DATA, handle)
        self.addCleanup(Path(handle.name).unlink)
        return subprocess.run([sys.executable, str(SCRIPT), *args, handle.name], capture_output=True, text=True)

    def test_should_print_the_median_and_p90_of_each_metric_given_csv(self):
        result = self.run_script("--csv")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(
            result.stdout.splitlines(),
            [
                "StartupBenchmarks.shouldMeasureColdStartupGivenPartialCompilation/timeToInitialDisplayMs/median,812.40",
                "StartupBenchmarks.shouldMeasureColdStartupGivenPartialCompilation/timeToInitialDisplayMs/p90,826.48",
                "SearchBenchmark.shouldMeasureSearchJourneyFramesGivenPartialCompilation/frameDurationCpuMs/median,6.10",
                "SearchBenchmark.shouldMeasureSearchJourneyFramesGivenPartialCompilation/frameDurationCpuMs/p90,12.25",
                "SearchBenchmark.shouldMeasureSearchJourneyFramesGivenPartialCompilation/frameOverrunMs/median,-4.00",
                "SearchBenchmark.shouldMeasureSearchJourneyFramesGivenPartialCompilation/frameOverrunMs/p90,3.50",
            ],
        )

    def test_should_print_the_table_given_no_flag(self):
        result = self.run_script()
        self.assertEqual(result.returncode, 0, result.stderr)
        lines = result.stdout.splitlines()
        self.assertEqual(lines[0], "| Benchmark | Metric | P50 | P90 | CV | Runs |")
        self.assertIn("| StartupBenchmarks.shouldMeasureColdStartupGivenPartialCompilation | timeToInitialDisplayMs | 812.40 |  | 0.050 | 3 |", lines)
        self.assertEqual(len(lines), 5)


if __name__ == "__main__":
    unittest.main()
