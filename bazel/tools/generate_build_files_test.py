import json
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
        overlay = TESTDATA / models / "tree"
        if overlay.exists():
            copy_tree(overlay, self.root)
        root_projects = ["--root-project", root_project] if root_project else []
        return subprocess.run(
            [sys.executable, str(GENERATOR), "--root", str(self.root), "--model-dir", str(TESTDATA / models / "models"), *root_projects, *arguments],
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

    def test_should_exit_one_naming_the_module_and_the_plugin_given_a_plugin_target_that_is_not_a_kmp_module_attribute(self):
        self.assert_fails_naming("errors/plugin_attribute", ":lib", ":lib", "org.example.unlisted", "unlisted", "kmp_module")

    def test_should_read_the_plugin_attributes_given_the_checked_in_kmp_module(self):
        attributes = generate_build_files.read_plugin_attributes(RULES / "kmp/kmp_module.bzl")

        self.assertEqual(attributes, {"metro", "serialization"})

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

    def test_should_exit_one_naming_the_module_given_a_source_set_that_is_not_a_fragment(self):
        self.assert_fails_naming("errors/source_set", ":lib", ":lib", "lib/src/customMain/kotlin", "FRAGMENTS")

    def test_should_exit_one_naming_the_module_given_a_database_without_one_dialect(self):
        self.assert_fails_naming("errors/dialect_count", ":lib", ":lib", "FixtureDatabase", "dialect")

    def test_should_exit_one_naming_the_file_given_a_plugin_target_that_is_not_literal(self):
        self.assert_fails_naming("errors/plugin_build_literal", ":lib", "bazel/rules/plugins/BUILD.bazel", "kmp_compiler_plugin", "id")

    def test_should_exit_one_naming_the_module_given_a_coordinate_missing_from_the_simulator_lock(self):
        self.assert_fails_naming("errors/maven_lock_simulator", ":lib", ":lib", "org.example:runtime:1.0.0", "ios_simulator_arm64")

    def test_should_exit_one_naming_the_module_given_a_coordinate_missing_from_the_device_lock(self):
        self.assert_fails_naming("errors/maven_lock_device", ":lib", ":lib", "org.example:runtime:1.0.0", "ios_arm64")

    def test_should_exit_one_naming_the_module_given_a_tool_missing_from_the_tools_lock(self):
        self.assert_fails_naming("errors/maven_lock_tools", ":lib", ":lib", "org.example.ksp:common-processor:1.0.0", "tools")

    def test_should_exit_one_naming_the_module_given_a_coordinate_that_is_both_a_dependency_and_a_tool(self):
        self.assert_fails_naming("errors/platform_union", ":lib", ":lib", "org.example.ksp:common-processor:1.0.0", "ios_arm64")

    def test_should_exit_one_naming_the_module_given_a_dependency_without_a_model(self):
        self.assert_fails_naming("errors/missing_model", ":lib", ":lib", ":absent", "export")

    def test_should_exit_one_naming_the_module_given_a_framework_without_a_bundle_id(self):
        self.assert_fails_naming("errors/bundle_id", ":lib", ":lib", "bundleId")

    def test_should_exit_one_naming_the_module_given_moko_resources_without_the_resources_dependency(self):
        self.assert_fails_naming("errors/moko_resources", ":lib", ":lib", "dev.icerock.moko:resources")

    def test_should_exit_one_naming_the_module_given_a_plugin_that_differs_between_modules(self):
        self.assert_fails_naming("errors/plugin_differs", ":lib", ":other", "dev.zacsweers.metro.compiler", ":lib")

    def test_should_write_every_output_and_name_the_pin_command_given_a_coordinate_missing_from_the_lock(self):
        result = self.generate("lock_bump", ":lib")

        self.assertEqual(result.returncode, 1)
        self.assertEqual(len(result.stderr.strip().splitlines()), 1, result.stderr)
        for message in [":lib", "org.example:runtime:1.1.0", "bazel run @maven//:pin"]:
            self.assertIn(message, result.stderr)
        self.assertIn("org.example:runtime:1.1.0", (self.root / "bazel/generated.MODULE.bazel").read_text())
        self.assertTrue((self.root / "lib/BUILD.bazel").exists())
        self.assertTrue((self.root / "bazel/rules/plugins/options.bzl").exists())

    def test_should_exit_zero_given_the_lock_that_holds_the_written_coordinate(self):
        self.generate("lock_bump", ":lib")
        lock_path = self.root / "bazel/maven_lock.json"
        lock = json.loads(lock_path.read_text())
        for platform in ["ios_simulator_arm64", "ios_arm64"]:
            lock["platforms"][platform]["org.example:runtime"]["version"] = "1.1.0"
        lock_path.write_text(json.dumps(lock))

        result = self.generate("lock_bump", ":lib")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.generate("lock_bump", ":lib", "--check").returncode, 0)

    def test_should_write_every_output_given_a_missing_lock_file(self):
        (self.root / "bazel/maven_lock.json").unlink()

        result = self.generate("lock_bump", ":lib")

        self.assertEqual(result.returncode, 1)
        self.assertEqual(len(result.stderr.strip().splitlines()), 1, result.stderr)
        for message in [":lib", "maven_lock.json", "bazel run @maven//:pin"]:
            self.assertIn(message, result.stderr)
        self.assertNotIn("Traceback", result.stderr)
        self.assertIn("org.example:runtime:1.1.0", (self.root / "bazel/generated.MODULE.bazel").read_text())
        self.assertTrue((self.root / "lib/BUILD.bazel").exists())
        self.assertTrue((self.root / "bazel/rules/plugins/options.bzl").exists())

    def test_should_name_the_first_module_and_every_output_given_a_missing_lock_file_and_many_modules(self):
        (self.root / "bazel/maven_lock.json").unlink()

        result = self.generate("full", ":framework")

        self.assertEqual(result.returncode, 1)
        self.assertTrue(result.stderr.startswith(":framework:"), result.stderr)
        self.assertEqual(len(result.stderr.strip().splitlines()), 1, result.stderr)

    def test_should_list_the_missing_coordinates_in_order_given_a_lock_that_lacks_two(self):
        lock_path = self.root / "bazel/maven_lock.json"
        lock = json.loads(lock_path.read_text(encoding="utf-8"))
        for platform in ["ios_simulator_arm64", "ios_arm64"]:
            del lock["platforms"][platform]["org.example:runtime"]
            del lock["platforms"][platform]["org.example:driver"]
        lock_path.write_text(json.dumps(lock), encoding="utf-8")

        result = self.generate("full", ":framework")

        lines = result.stderr.strip().splitlines()
        self.assertEqual(result.returncode, 1)
        self.assertEqual(len(lines), 2, result.stderr)
        self.assertIn("org.example:driver:1.0.0", lines[0])
        self.assertIn("org.example:runtime:1.0.0", lines[1])

    def test_should_write_nothing_given_check_and_a_coordinate_missing_from_the_lock(self):
        result = self.generate("lock_bump", ":lib", "--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("bazel run @maven//:pin", result.stderr)
        self.assertFalse((self.root / "bazel/generated.MODULE.bazel").exists())
        self.assertFalse((self.root / "lib/BUILD.bazel").exists())

    def test_should_read_the_default_root_projects_given_no_root_project_argument(self):
        result = self.generate("defaults", None)

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue((self.root / "ios-framework/BUILD.bazel").exists())
        self.assertTrue((self.root / "core/test-tags/BUILD.bazel").exists())
        self.assertIn("static = False", (self.root / "ios-framework/BUILD.bazel").read_text(encoding="utf-8"))

    def test_should_read_the_plugin_targets_given_the_checked_in_plugins_build_file(self):
        plugins = generate_build_files.read_plugins(RULES / "plugins/BUILD.bazel")

        self.assertEqual(sorted(plugin["name"] for plugin in plugins.values()), ["metro", "serialization"])
        self.assertEqual(plugins["dev.zacsweers.metro.compiler"]["native_jars"], ["@metro_compiler//file"])

    def test_should_exit_one_naming_the_lock_given_a_lock_that_is_not_json(self):
        self.assert_fails_naming("errors/lock_invalid", ":lib", "maven_lock.json", "JSON")

    def test_should_exit_one_naming_the_option_given_a_lock_outside_the_root(self):
        outside = self.root.parent / (self.root.name + "-outside-lock.json")
        shutil.copyfile(self.root / "bazel/maven_lock.json", outside)
        self.addCleanup(outside.unlink)

        result = self.generate("lock_bump", ":lib", "--lock", str(outside))

        self.assertEqual(result.returncode, 1)
        self.assertEqual(len(result.stderr.strip().splitlines()), 1, result.stderr)
        self.assertIn("--lock", result.stderr)
        self.assertIn("--root", result.stderr)

    def test_should_exit_one_naming_the_file_given_a_plugin_target_with_no_id(self):
        self.assert_fails_naming("errors/plugin_no_id", ":lib", "bazel/rules/plugins/BUILD.bazel:1", "literal id")

    def test_should_exit_one_naming_the_file_given_native_jars_that_are_not_literal(self):
        self.assert_fails_naming("errors/plugin_jars_not_literal", ":lib", "bazel/rules/plugins/BUILD.bazel:1", "native_jars")

    def test_should_exit_one_naming_the_file_given_a_plugin_with_two_native_jars(self):
        self.assert_fails_naming("errors/plugin_two_jars", ":lib", "bazel/rules/plugins/BUILD.bazel:1", "native_jars", "@metro_extra//file")

    def test_should_exit_one_naming_the_module_given_a_dialect_from_a_project(self):
        self.assert_fails_naming("errors/dialect_project", ":lib", ":lib", "FixtureDatabase", "Maven artifact")

    def test_should_exit_one_naming_the_module_given_a_dialect_from_another_group(self):
        self.assert_fails_naming("errors/dialect_group", ":lib", ":lib", "org.other:sqlite-3-25-dialect:2.3.2")

    def test_should_read_every_jar_and_skip_a_commented_id_given_a_multiline_plugin_declaration(self):
        build_file = self.root / "BUILD.bazel"
        build_file.write_text(
            "load(\"@rules_kmp//kotlin:defs.bzl\", \"kmp_compiler_plugin\")\n\n"
            "kmp_compiler_plugin(\n"
            "    name = \"metro\",\n"
            "    # id = \"wrong.commented.id\",\n"
            "    id = \"dev.zacsweers.metro.compiler\",\n"
            "    native_jars = [\n"
            "        \"@metro_compiler//file\",\n"
            "    ],\n"
            ")\n"
        )

        plugins = generate_build_files.read_plugins(build_file)

        self.assertEqual(plugins, {"dev.zacsweers.metro.compiler": {"name": "metro", "id": "dev.zacsweers.metro.compiler", "native_jars": ["@metro_compiler//file"]}})

    def test_should_name_the_pin_command_and_no_differing_file_given_check_and_only_a_lock_gap(self):
        self.generate("lock_bump", ":lib")

        result = self.generate("lock_bump", ":lib", "--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("bazel run @maven//:pin", result.stderr)
        self.assertNotIn("differ", result.stderr)

    def test_should_name_a_file_cut_inside_a_multibyte_character_given_check_and_repair_it_given_a_write(self):
        self.generate_full()
        path = self.root / "bazel/generated.MODULE.bazel"
        complete = path.read_bytes()
        path.write_bytes(complete[: complete.index("é".encode()) + 1])

        check = self.generate("full", ":framework", "--check")
        write = self.generate("full", ":framework")

        self.assertEqual(check.returncode, 1)
        self.assertIn("bazel/generated.MODULE.bazel", check.stderr)
        self.assertNotIn("Traceback", check.stderr)
        self.assertEqual(write.returncode, 0, write.stderr)
        self.assertEqual(path.read_bytes(), complete)

    def test_should_delete_a_generated_build_file_of_a_module_that_left_the_closure_given_a_write(self):
        result = self.generate("stale", ":lib")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertFalse((self.root / "old/module/BUILD.bazel").exists())
        self.assertTrue((self.root / "hand/BUILD.bazel").exists())
        self.assertTrue((self.root / "lib/BUILD.bazel").exists())

    def test_should_name_a_generated_build_file_of_a_module_that_left_the_closure_given_check(self):
        self.generate("stale", ":lib")
        stale = self.root / "old/module/BUILD.bazel"
        stale.parent.mkdir(parents=True, exist_ok=True)
        stale.write_text(generate_build_files.HEADER + "load()\n")

        result = self.generate("stale", ":lib", "--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("old/module/BUILD.bazel", result.stderr)
        self.assertNotIn("hand/BUILD.bazel", result.stderr)
        self.assertTrue(stale.exists())

    def test_should_keep_a_symlinked_build_file_given_a_write_and_given_check(self):
        self.generate_full()
        target = self.root / "real.bazel"
        target.write_text(generate_build_files.HEADER + "load()\n")
        link = self.root / "linked/BUILD.bazel"
        link.parent.mkdir()
        link.symlink_to(target)

        check = self.generate("full", ":framework", "--check")
        write = self.generate("full", ":framework")

        self.assertEqual(check.returncode, 0, check.stderr)
        self.assertEqual(write.returncode, 0, write.stderr)
        self.assertTrue(link.is_symlink())
        self.assertTrue(target.exists())

    def test_should_skip_a_folder_with_its_own_git_given_a_write_and_given_check(self):
        self.generate_full()
        for marker in ["directory", "file"]:
            nested = self.root / ("repo-" + marker)
            nested.mkdir()
            (nested / "BUILD.bazel").write_text(generate_build_files.HEADER + "load()\n")
            if marker == "directory":
                (nested / ".git").mkdir()
            else:
                (nested / ".git").write_text("gitdir: ../elsewhere\n")

        check = self.generate("full", ":framework", "--check")
        write = self.generate("full", ":framework")

        self.assertEqual(check.returncode, 0, check.stderr)
        self.assertEqual(write.returncode, 0, write.stderr)
        self.assertTrue((self.root / "repo-directory/BUILD.bazel").exists())
        self.assertTrue((self.root / "repo-file/BUILD.bazel").exists())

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
