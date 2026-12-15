import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

TOOLS = Path(__file__).parent
TESTDATA = TOOLS / "testdata"
GENERATOR = TOOLS / "generate_build_files.py"
RULES = TOOLS.parent / "rules"

sys.path.insert(0, str(TOOLS))
import generate_build_files


def copy_tree(source, destination):
    for path in sorted(source.rglob("*")):
        if path.is_file():
            relative = path.relative_to(source)
            target = destination / (relative.with_suffix("") if relative.suffix == ".fixture" else relative)
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, target)


class GenerateBuildFilesTest(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.root, ignore_errors=True)
        copy_tree(TESTDATA / "tree", self.root)

    def generate(self, models, root_project, *arguments):
        return subprocess.run(
            [sys.executable, str(GENERATOR), "--root", str(self.root), "--model-dir", str(TESTDATA / models / "models"), "--root-project", root_project, *arguments],
            capture_output=True,
            text=True,
        )

    def generate_full(self):
        result = self.generate("full", ":framework")
        self.assertEqual(result.returncode, 0, result.stderr)

    def assert_matches_expected(self, case, relative):
        expected = (TESTDATA / case / "expected" / (relative + ".expected")).read_text()
        self.assertEqual((self.root / relative).read_text(), expected)

    def assert_fails_naming(self, case, root_project, *messages):
        result = self.generate(case, root_project)
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertEqual(len(result.stderr.strip().splitlines()), 1, result.stderr)
        for message in messages:
            self.assertIn(message, result.stderr)

    def test_should_write_srcs_deps_and_maven_deps_given_a_plain_module(self):
        self.generate_full()
        self.assert_matches_expected("full", "lib/api/BUILD.bazel")

    def test_should_write_ksp_sqldelight_and_build_config_given_a_data_module(self):
        self.generate_full()
        self.assert_matches_expected("full", "lib/data/BUILD.bazel")

    def test_should_write_the_moko_settings_given_a_resources_module(self):
        self.generate_full()
        self.assert_matches_expected("full", "lib/strings/BUILD.bazel")

    def test_should_write_the_plugin_flags_opt_ins_and_kmp_framework_given_a_framework_module(self):
        self.generate_full()
        self.assert_matches_expected("full", "framework/BUILD.bazel")

    def test_should_write_the_maven_tools_the_metro_jar_and_the_build_config_given_the_modules(self):
        self.generate_full()
        self.assert_matches_expected("full", "bazel/generated.MODULE.bazel")

    def test_should_write_the_plugin_options_given_the_compiler_plugins(self):
        self.generate_full()
        self.assert_matches_expected("full", "bazel/rules/plugins/options.bzl")

    def test_should_write_the_checked_in_options_given_the_metro_options_of_the_gradle_model(self):
        result = self.generate("metro_options", ":lib")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual((self.root / "bazel/rules/plugins/options.bzl").read_text(), (RULES / "plugins/options.bzl").read_text())

    def test_should_read_every_convention_given_the_checked_in_conventions(self):
        conventions = generate_build_files.read_assignments(RULES / "kmp/conventions.bzl")
        self.assertEqual(
            sorted(conventions),
            ["BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "KOTLIN_VERSION", "LANGUAGE_VERSION", "REFINES", "TARGETS"],
        )

    def test_should_write_secret_names_only_given_a_model_with_secret_fields(self):
        result = self.generate("secrets", ":lib")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assert_matches_expected("secrets", "bazel/generated.MODULE.bazel")
        self.assertIn('secrets = ["TMDB_API_KEY", "TRAKT_CLIENT_SECRET"]', (self.root / "bazel/generated.MODULE.bazel").read_text())

    def test_should_exit_one_naming_the_module_given_a_source_folder_it_cannot_map(self):
        self.assert_fails_naming("errors/source_folder", ":lib", ":lib", "lib/src/commonMain/java")

    def test_should_exit_one_naming_the_module_given_a_ksp_processor_from_a_project(self):
        self.assert_fails_naming("errors/ksp_project", ":lib", ":lib", ":processor", "Maven artifact")

    def test_should_exit_one_naming_the_module_given_a_sqldelight_dialect_without_a_tool(self):
        self.assert_fails_naming("errors/dialect", ":lib", ":lib", "sqlite-9-99-dialect", "SQLDELIGHT_DIALECTS")

    def test_should_exit_one_naming_the_module_given_a_compiler_plugin_id_without_a_target(self):
        self.assert_fails_naming("errors/plugin_id", ":lib", ":lib", "com.example.unknown", "kmp_compiler_plugin")

    def test_should_exit_one_naming_the_module_given_a_missing_convention_option(self):
        self.assert_fails_naming("errors/convention_option", ":lib", ":lib", "-Xexplicit-api=strict", "BASE_KOTLINC_OPTS")

    def test_should_exit_one_naming_the_module_given_a_missing_convention_opt_in(self):
        self.assert_fails_naming("errors/convention_opt_in", ":lib", ":lib", "kotlin.uuid.ExperimentalUuidApi", "BASE_OPT_INS")

    def test_should_exit_one_naming_the_module_given_another_language_version(self):
        self.assert_fails_naming("errors/language_version", ":lib", ":lib", "2.4", "LANGUAGE_VERSION")

    def test_should_exit_one_naming_the_module_given_another_kotlin_version(self):
        self.assert_fails_naming("errors/kotlin_version", ":lib", ":lib", "2.4.21", "KOTLIN_VERSION")

    def test_should_exit_one_naming_the_module_given_a_maven_coordinate_not_in_the_lock(self):
        self.assert_fails_naming("errors/maven_lock", ":lib", ":lib", "org.example:unlocked:1.0.0", "@maven//:pin")

    def test_should_exit_one_naming_the_module_given_a_dependency_without_a_model(self):
        self.assert_fails_naming("errors/missing_model", ":lib", ":lib", ":absent", "export")

    def test_should_exit_one_naming_the_module_given_a_framework_without_a_bundle_id(self):
        self.assert_fails_naming("errors/bundle_id", ":lib", ":lib", "bundleId")

    def test_should_exit_one_naming_the_module_given_moko_resources_without_the_resources_dependency(self):
        self.assert_fails_naming("errors/moko_resources", ":lib", ":lib", "dev.icerock.moko:resources")

    def test_should_exit_one_naming_the_module_given_a_plugin_that_differs_between_modules(self):
        self.assert_fails_naming("errors/plugin_differs", ":lib", ":other", "dev.zacsweers.metro.compiler", ":lib")

    def test_should_write_nothing_and_name_the_file_given_check_and_a_differing_output(self):
        self.generate_full()
        (self.root / "lib/api/BUILD.bazel").write_text("changed\n")
        (self.root / "bazel/rules/plugins/options.bzl").unlink()
        before = {path: (path.read_text(), path.stat().st_mtime_ns) for path in self.root.rglob("*") if path.is_file()}

        result = self.generate("full", ":framework", "--check")

        after = {path: (path.read_text(), path.stat().st_mtime_ns) for path in self.root.rglob("*") if path.is_file()}
        self.assertEqual(result.returncode, 1)
        self.assertIn("lib/api/BUILD.bazel", result.stderr)
        self.assertIn("bazel/rules/plugins/options.bzl", result.stderr)
        self.assertNotIn("lib/data/BUILD.bazel", result.stderr)
        self.assertEqual(after, before)

    def test_should_exit_zero_given_check_and_no_difference(self):
        self.generate_full()

        result = self.generate("full", ":framework", "--check")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stderr, "")


if __name__ == "__main__":
    unittest.main()
