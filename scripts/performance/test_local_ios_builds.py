import unittest
from pathlib import Path

from local_ios_builds import AUTH_MANAGER, SETTINGS_VIEW, WORK, edited

REPOSITORY = Path(__file__).resolve().parents[2]


class LocalIosBuildsTest(unittest.TestCase):
    def test_should_change_the_source_differently_given_two_runs_of_a_case(self):
        for case, path in (("swift", SETTINGS_VIEW), ("kotlin-private", AUTH_MANAGER), ("kotlin-public", AUTH_MANAGER)):
            text = (REPOSITORY / path).read_text()
            self.assertEqual(len({text, edited(case, text, 1), edited(case, text, 2)}), 3, case)

    def test_should_use_the_visibility_of_the_case_given_a_kotlin_edit(self):
        self.assertIn("private fun", edited("kotlin-private", "", 1))
        self.assertIn("public fun", edited("kotlin-public", "", 1))

    def test_should_find_the_work_line_given_the_output_of_each_tool(self):
        self.assertTrue(WORK["gradle"].search("x\n1200 actionable tasks: 14 executed, 1186 up-to-date\n"))
        self.assertTrue(WORK["bazel"].search("INFO: 5 processes: 1 internal, 4 darwin-sandbox.\n"))


if __name__ == "__main__":
    unittest.main()
