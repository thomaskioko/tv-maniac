import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("gradle-profiler-csv.py")
HEADER = "Scenario,Tool,Tasks,Phase,Iteration,Sample,Duration,Count\n"


def row(scenario, phase, iteration, duration, sample="total execution time"):
    return f"{scenario},Gradle 9.7.1,:app:assembleDebug,{phase},{iteration},{sample},{duration},1\n"


class GradleProfilerCsvTest(unittest.TestCase):
    def run_script(self, text):
        with tempfile.NamedTemporaryFile("w", suffix=".csv", delete=False) as handle:
            handle.write(text)
        self.addCleanup(Path(handle.name).unlink)
        return subprocess.run([sys.executable, str(SCRIPT), handle.name], capture_output=True, text=True)

    def test_should_print_median_and_p90_in_seconds_given_two_scenarios(self):
        lines = [row("clean_build", "WARM_UP", 1, 900000)]
        lines += [row("clean_build", "MEASURE", i, ms) for i, ms in enumerate([300000, 310000, 320000, 330000, 340000, 350000, 360000, 370000, 380000, 500000], 1)]
        lines += [row("configuration_cache_reused", "MEASURE", i, ms) for i, ms in enumerate([600, 700, 650], 1)]
        result = self.run_script(HEADER + "".join(lines))
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(
            result.stdout.splitlines(),
            ["clean_build/median,345.00", "clean_build/p90,380.00", "configuration_cache_reused/median,0.65", "configuration_cache_reused/p90,0.70"],
        )

    def test_should_skip_warm_up_builds_and_other_samples(self):
        lines = [row("help", "WARM_UP", 1, 8000), row("help", "MEASURE", 1, 500), row("help", "MEASURE", 1, 99000, sample="garbage collection time")]
        result = self.run_script(HEADER + "".join(lines))
        self.assertEqual(result.stdout.splitlines(), ["help/median,0.50", "help/p90,0.50"])

    def test_should_print_the_times_given_the_rows_of_a_bazel_scenario(self):
        tasks = "build --config=ci //ios-framework:TvManiac_ios_simulator_arm64"
        lines = [
            f"ios_data_api_abi_bazel,bazel,{tasks},WARM_UP,1,total execution time,13530.44,1\n",
            f"ios_data_api_abi_bazel,bazel,{tasks},MEASURE,1,total execution time,3180.92,1\n",
        ]
        result = self.run_script(HEADER + "".join(lines))
        self.assertEqual(result.stdout.splitlines(), ["ios_data_api_abi_bazel/median,3.18", "ios_data_api_abi_bazel/p90,3.18"])

    def test_should_fail_given_a_wide_format_file(self):
        result = self.run_script("scenario,clean_build\nmeasured build #1,300000\n")
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("not a long format", result.stderr)

    def test_should_fail_given_a_scenario_name_with_a_comma(self):
        result = self.run_script(HEADER + row("Configuration, cache reused", "MEASURE", 1, 600))
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Expected 8 columns", result.stderr)

    def test_should_fail_given_no_measured_builds(self):
        result = self.run_script(HEADER + row("help", "WARM_UP", 1, 8000))
        self.assertNotEqual(result.returncode, 0)


if __name__ == "__main__":
    unittest.main()
