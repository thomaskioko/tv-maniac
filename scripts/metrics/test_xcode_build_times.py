import importlib.util
import json
import plistlib
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("times", Path(__file__).with_name("xcode-build-times.py"))
times = importlib.util.module_from_spec(spec)
spec.loader.exec_module(times)


def main(scheme="tv-maniac"):
    return dict(type="main", schema=scheme, duration=20, buildStatus="succeeded", machineName="private")


class XcodeBuildTimesTest(unittest.TestCase):
    def test_should_use_wall_time_and_keep_only_safe_target_names_given_overlapping_steps(self):
        rows = [main(), dict(type="target", title="Run pre-actions", duration=1.23),
                dict(type="detail", title="Run /private/script", duration=1.21),
                dict(type="target", title="Build target /private/path", duration=30)]
        rows.extend(dict(type="target", title=f"Build target UI-{duration}", duration=duration) for duration in range(10, 17))
        result = times.timings(rows, "tv-maniac")
        self.assertEqual(20, result["buildSeconds"])
        self.assertEqual(1.23, result["preActionSeconds"])
        self.assertEqual([16, 15, 14, 13, 12], [target["seconds"] for target in result["slowestTargets"]])
        self.assertNotIn("private", json.dumps(result))

    def test_should_leave_an_unknown_pre_action_blank_given_a_failed_build(self):
        result = times.timings([dict(main(), buildStatus="failed")], "tv-maniac")
        self.assertFalse(result["succeeded"])
        self.assertIsNone(result["preActionSeconds"])

    def test_should_reject_a_different_scheme_or_invalid_duration(self):
        for row in (main("Snapshots"), dict(main(), duration=float("nan")), dict(main(), duration=-1)):
            with self.assertRaises(ValueError):
                times.timings([row], "tv-maniac")

    @patch("builtins.print")
    def test_should_name_the_restored_caches_in_the_summary(self, output):
        for key, compilation, swift in (("cas-abc", "restored from cas-abc", "true"), ("", "empty", "false")):
            with patch.dict(times.os.environ, COMPILATION_CACHE=key, SWIFT_PACKAGE_CACHE=swift):
                output.reset_mock()
                times.summary([], times.caches())
                text = "\n".join(str(call.args[0]) for call in output.call_args_list)
                self.assertIn(f"Compilation cache: {compilation}.", text)
                self.assertIn("cache: exact match." if swift == "true" else "cache: no exact match.", text)
                self.assertEqual(times.caches(), {"compilation": key, "swiftPackages": swift == "true"})

    @patch("sys.stderr")
    def test_should_keep_snapshots_given_a_missing_app_timestamp(self, warnings):
        title = "Building project tv-maniac for testing with scheme "
        logs = {"app": dict(title=title + "tv-maniac", fileName="app.xcactivitylog"),
                "tests": dict(title=title + "Snapshots", fileName="tests.xcactivitylog", timeStartedRecording=1)}
        with tempfile.TemporaryDirectory() as directory, patch.object(times, "parse_log") as parse:
            root = Path(directory)
            (root / "LogStoreManifest.plist").write_bytes(plistlib.dumps({"logs": logs}))
            parse.return_value = {"scheme": "Snapshots"}
            self.assertEqual([{"scheme": "Snapshots"}], times.builds("parser", root))
            warnings.write.assert_any_call("::warning::Could not read build timings for tv-maniac")

    @patch("sys.stderr")
    def test_should_keep_the_other_scheme_given_a_broken_log_and_ignore_clean_and_older_logs(self, warnings):
        title = "Building project tv-maniac for testing with scheme "
        logs = {str(start): dict(title=name, fileName=f"{start}.xcactivitylog", timeStartedRecording=start)
                for start, name in enumerate(["Cleaning project tv-maniac", title + "tv-maniac",
                                          title + "Snapshots", title + "tv-maniac"])}
        with tempfile.TemporaryDirectory() as directory, patch.object(times, "parse_log") as parse:
            root = Path(directory)
            self.assertEqual([], times.builds("parser", root))
            (root / "LogStoreManifest.plist").write_bytes(plistlib.dumps({"logs": logs}))
            parse.side_effect = [subprocess.TimeoutExpired("parser", 30), {"scheme": "Snapshots"}]
            self.assertEqual([{"scheme": "Snapshots"}], times.builds("parser", root))
            warnings.write.assert_any_call("::warning::No Xcode build log manifest")
            self.assertEqual(["3.xcactivitylog", "2.xcactivitylog"],
                             [call.args[1].name for call in parse.call_args_list])


if __name__ == "__main__":
    unittest.main()
