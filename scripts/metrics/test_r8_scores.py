import json
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

SCRIPT = Path(__file__).with_name("r8-scores.py")
ROOT = "/repo/"
REPORT = {
    "buildInfo": {"liveClassCount": 10, "liveFieldCount": 20, "liveMethodCount": 40},
    "keepConstraintsTable": [
        {"id": 1, "constraints": []},
        {"id": 2, "constraints": ["DONT_OBFUSCATE", "DONT_OPTIMIZE", "DONT_SHRINK"]},
        {"id": 3, "constraints": ["DONT_OPTIMIZE"]},
    ],
    "fileOriginTable": [{"id": 1, "filename": "/repo/app/proguard-rules.pro"}, {"id": 2, "filename": "/cache/transformed/proguard.txt"}],
    "keepRuleKeepRadiusTable": [
        {
            "source": "-keep class com.example.** { *; }",
            "constraintsId": 2,
            "origin": {"fileOriginId": 1, "lineNumber": 7},
            "keepRadius": {"classKeepRadius": [1, 2], "fieldKeepRadius": [1], "methodKeepRadius": [1, 2, 3, 4]},
        },
        {
            "source": "-keepclassmembers class *\n  { native <methods>; }",
            "constraintsId": 3,
            "origin": {"fileOriginId": 2, "lineNumber": 3},
            "keepRadius": {"classKeepRadius": [2, 3, 4]},
        },
        {
            "source": "-dontwarn com.example.**",
            "constraintsId": 1,
            "origin": {"fileOriginId": 2, "lineNumber": 9},
            "keepRadius": {"classKeepRadius": [5, 6, 7, 8, 9]},
        },
    ],
}


class R8ScoresTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        self.report = self.root / "configanalyzer.html"
        self.report.write_text(f'<html><script id="keepradius-data" type="application/json">{json.dumps(REPORT)}</script></html>')

    def run_script(self, *args):
        return subprocess.run([sys.executable, str(SCRIPT), str(self.report), "--root", ROOT, *args], check=True, capture_output=True, text=True).stdout

    def last(self, value):
        path = self.root / "r8.json"
        path.write_text(json.dumps([{"date": "2026-12-11T00:00:00Z", "commit": "a", "event": "push", "values": {"classes/optimization": value}}]))
        return str(path)

    def test_should_print_each_score_given_a_report(self):
        lines = dict(line.split(",") for line in self.run_script().splitlines())

        self.assertEqual(lines["classes/shrinking"], "80.0")
        self.assertEqual(lines["classes/optimization"], "60.0")
        self.assertEqual(lines["classes/obfuscation"], "80.0")
        self.assertEqual(lines["fields/optimization"], "95.0")
        self.assertEqual(lines["methods/shrinking"], "90.0")
        self.assertEqual(len(lines), 9)

    def test_should_print_the_size_of_the_first_dex_file_given_an_apk(self):
        apk = self.root / "app.apk"
        with zipfile.ZipFile(apk, "w") as archive:
            archive.writestr("classes.dex", b"x" * 1234)
            archive.writestr("classes2.dex", b"x" * 99)

        self.assertIn("classes.dex,1234", self.run_script("--apk", str(apk)).splitlines())

    def test_should_name_the_largest_rules_given_a_drop_of_more_than_one_point(self):
        body = self.run_script("--drop-from", self.last(65.0))

        self.assertIn("dropped from 65.0% to 60.0%", body)
        rules = [line for line in body.splitlines() if line.startswith("- ")]
        self.assertEqual(rules[0], "- 3 classes: `-keepclassmembers class * { native <methods>; }`, from a library")
        self.assertEqual(rules[1], "- 2 classes: `-keep class com.example.** { *; }`, from `app/proguard-rules.pro:7`")
        self.assertEqual(len(rules), 2)

    def test_should_print_nothing_given_a_drop_of_one_point_or_less(self):
        self.assertEqual(self.run_script("--drop-from", self.last(61.0)), "")

    def test_should_print_nothing_given_a_rise(self):
        self.assertEqual(self.run_script("--drop-from", self.last(50.0)), "")

    def test_should_print_nothing_given_no_earlier_entry(self):
        self.assertEqual(self.run_script("--drop-from", str(self.root / "missing.json")), "")


if __name__ == "__main__":
    unittest.main()
