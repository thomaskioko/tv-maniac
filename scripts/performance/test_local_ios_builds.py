import os
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import local_ios_builds
from local_ios_builds import SOURCES, WORK, edited, measure

REPOSITORY = Path(__file__).resolve().parents[2]


class LocalIosBuildsTest(unittest.TestCase):
    def test_should_change_the_source_differently_given_two_runs_of_a_case(self):
        for case, path in SOURCES.items():
            text = (REPOSITORY / path).read_text()
            self.assertEqual(len({text, edited(case, text, 1), edited(case, text, 2)}), 3, case)

    def test_should_add_a_public_function_only_given_the_public_case(self):
        public, private = (edited(case, (REPOSITORY / SOURCES[case]).read_text(), 1) for case in ("kotlin-public", "kotlin-private"))
        self.assertIn("public fun buildTimeProbe1", public)
        self.assertNotIn("buildTimeProbe", private)

    def measure_private_edit(self, logged, fails=False):
        source = Path(SOURCES["kotlin-private"])
        original = (REPOSITORY / source).read_text()
        built = []

        def build(tool, command, log):
            built.append(source.read_text())
            log.write_text(logged)
            if fails and len(built) > 1:
                raise SystemExit("The build failed")
            return 1.0, ""

        with tempfile.TemporaryDirectory() as folder:
            self.addCleanup(os.chdir, os.getcwd())
            os.chdir(folder)
            source.parent.mkdir(parents=True)
            source.write_text(original)
            with mock.patch.object(local_ios_builds, "build", build):
                try:
                    return measure("bazel", [], "kotlin-private", 2, Path(folder))
                finally:
                    self.assertEqual(source.read_text(), original)
                    self.assertNotEqual(built[1], original)
                    os.chdir(REPOSITORY)

    def test_should_restore_the_source_given_a_measured_case(self):
        self.assertEqual(len(self.measure_private_edit("Processing and signing tv-maniac")), 2)

    def test_should_stop_and_restore_the_source_given_an_edit_that_builds_no_new_app(self):
        with self.assertRaises(SystemExit):
            self.measure_private_edit("Target //ios:tv-maniac up-to-date")

    def test_should_restore_the_source_given_a_failed_build(self):
        with self.assertRaises(SystemExit):
            self.measure_private_edit("", fails=True)

    def test_should_find_the_work_line_given_the_output_of_each_tool(self):
        self.assertTrue(WORK["gradle"].search("x\n1200 actionable tasks: 14 executed, 1186 up-to-date\n"))
        self.assertTrue(WORK["bazel"].search("INFO: 5 processes: 1 internal, 4 darwin-sandbox.\n"))


if __name__ == "__main__":
    unittest.main()
