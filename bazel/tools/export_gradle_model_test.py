#!/usr/bin/env python3
"""Runs bazel/tools/export_gradle_model.init.gradle on the Gradle project of testdata/export_project.

It needs Gradle and the network, so Bazel does not run it: python3 bazel/tools/export_gradle_model_test.py
"""

import json
import os
import re
import shutil
import subprocess
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
INIT_SCRIPT = ROOT / "bazel/tools/export_gradle_model.init.gradle"
FIXTURE = ROOT / "bazel/tools/testdata/export_project"
CATALOG = ROOT / "gradle/libs.versions.toml"
FAKE_LOCAL_VALUE = "fake-export-secret-41d2"
FAKE_ENVIRONMENT_VALUE = "fake-export-secret-env-77"
FAKE_EDITED_VALUE = "fake-edited-value"
FAKE_LATE_VALUE = "fake-late-value"


def catalog_version(plugin_id):
    catalog = CATALOG.read_text(encoding="utf-8")
    reference = re.search(r'id\s*=\s*"%s",\s*version\.ref\s*=\s*"([^"]+)"' % re.escape(plugin_id), catalog).group(1)
    return re.search(r'^%s\s*=\s*"([^"]+)"' % re.escape(reference), catalog, re.M).group(1)


def copy_fixture(destination):
    versions = {
        "@APP_GRADLE_PLUGINS@": catalog_version("io.github.thomaskioko.gradle.plugins.multiplatform"),
        "@SPOTLESS@": catalog_version("com.diffplug.spotless"),
        "@KOTLIN@": catalog_version("org.jetbrains.kotlin.multiplatform"),
    }
    for path in sorted(FIXTURE.rglob("*")):
        if path.is_file():
            relative = path.relative_to(FIXTURE)
            target = destination / (relative.with_suffix("") if relative.suffix == ".fixture" else relative)
            target.parent.mkdir(parents=True, exist_ok=True)
            text = path.read_text(encoding="utf-8")
            for token, version in versions.items():
                text = text.replace(token, version)
            target.write_text(text, encoding="utf-8")
    (destination / "gradle").mkdir()
    for name in ["libs.versions.toml", "gradle-daemon-jvm.properties"]:
        shutil.copyfile(ROOT / "gradle" / name, destination / "gradle" / name)
    for source_set in ["commonMain", "customMain"]:
        sources = destination / "lib/src" / source_set / "kotlin"
        sources.mkdir(parents=True)
        (sources / "Source.kt").write_text("package fixture\n", encoding="utf-8")
    jar_folder = destination / "repo/fixture/plug/2.0"
    jar_folder.mkdir(parents=True)
    with zipfile.ZipFile(jar_folder / "plug-2.0.jar", "w") as jar:
        jar.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n")
    (jar_folder / "plug-2.0.pom").write_text(
        '<project><modelVersion>4.0.0</modelVersion><groupId>fixture</groupId><artifactId>plug</artifactId><version>2.0</version></project>\n',
        encoding="utf-8",
    )


def run_export(project_dir, model_dir, task, *extra_arguments):
    environment = {name: value for name, value in os.environ.items() if name != "APP_PROPERTIES"}
    environment["ENV_KEY"] = FAKE_ENVIRONMENT_VALUE
    environment["ENV_NAMED_LITERAL"] = FAKE_ENVIRONMENT_VALUE
    return subprocess.run(
        [
            str(ROOT / "gradlew"), "-p", str(project_dir), "-I", str(INIT_SCRIPT), task,
            "-Dorg.gradle.isolated-projects=false", "--no-configuration-cache", "--console=plain", "-q",
            "-Pbazel.modelDir=%s" % model_dir,
            *extra_arguments,
        ],
        capture_output=True,
        text=True,
        env=environment,
    )


class ExportGradleModelTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.directory = Path(tempfile.mkdtemp())
        cls.project = cls.directory / "project"
        cls.project.mkdir()
        copy_fixture(cls.project)
        (cls.project / "local.properties").write_text("LOCAL_KEY=%s\n" % FAKE_LOCAL_VALUE, encoding="utf-8")
        cls.model_dir = cls.directory / "model"
        cls.export = run_export(cls.project, cls.model_dir, ":lib:bazelModel")
        cls.literals_export = run_export(cls.project, cls.directory / "literals-model", ":literals:bazelModel")
        cls.edited_export = run_export(cls.project, cls.directory / "edited-model", ":literals:bazelModel", "-Pfixture.editLocal=true")
        cls.late_export = run_export(cls.project, cls.directory / "late-model", ":late:bazelModel")
        cls.broken_export = run_export(cls.project, cls.directory / "broken-model", ":broken:bazelModel")

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.directory, ignore_errors=True)

    def model(self):
        self.assertEqual(self.export.returncode, 0, self.export.stderr)
        return json.loads((self.model_dir / "lib/gradle-model.json").read_text(encoding="utf-8"))

    def test_should_keep_a_literal_string_field_given_a_build_config_with_secrets(self):
        self.assertEqual(self.model()["build_config"]["strings"], {"LITERAL_FIELD": "literal-value"})

    def test_should_name_the_local_the_environment_and_the_unset_fields_as_secrets(self):
        self.assertEqual(sorted(self.model()["build_config"]["secrets"]), ["ENV_KEY", "LOCAL_KEY", "UNSET_KEY"])

    def test_should_write_no_secret_value_given_a_local_file_removed_while_the_project_configures(self):
        self.model()
        self.assertFalse((self.project / "local.properties").exists())
        text = (self.model_dir / "lib/gradle-model.json").read_text(encoding="utf-8")
        self.assertNotIn(FAKE_LOCAL_VALUE, text)
        self.assertNotIn(FAKE_ENVIRONMENT_VALUE, text)

    def literals_model(self, export, model_folder):
        self.assertEqual(export.returncode, 0, export.stderr)
        return json.loads((self.directory / model_folder / "literals/gradle-model.json").read_text(encoding="utf-8"))["build_config"]

    def test_should_keep_a_literal_string_field_given_an_environment_variable_with_its_name(self):
        config = self.literals_model(self.literals_export, "literals-model")
        self.assertEqual(config["strings"]["ENV_NAMED_LITERAL"], "env-literal")
        self.assertNotIn("ENV_NAMED_LITERAL", config["secrets"])
        self.assertNotIn(FAKE_ENVIRONMENT_VALUE, json.dumps(config))

    def test_should_keep_a_literal_string_field_given_a_local_file_edited_while_the_project_configures(self):
        config = self.literals_model(self.edited_export, "edited-model")
        self.assertEqual(config["strings"]["EDITED_LITERAL"], "edited-literal")
        self.assertEqual(config["secrets"], [])
        self.assertNotIn(FAKE_EDITED_VALUE, json.dumps(config))

    def test_should_name_a_key_as_secret_and_write_no_value_given_a_key_present_only_while_the_field_resolves(self):
        self.assertEqual(self.late_export.returncode, 0, self.late_export.stderr)
        path = self.directory / "late-model/late/gradle-model.json"
        text = path.read_text(encoding="utf-8")
        config = json.loads(text)["build_config"]
        self.assertEqual(config["secrets"], ["LATE_KEY"])
        self.assertEqual(config["strings"], {})
        self.assertNotIn(FAKE_LATE_VALUE, text)

    def test_should_read_no_local_properties_and_no_environment_given_the_init_script(self):
        script = INIT_SCRIPT.read_text(encoding="utf-8")
        self.assertNotIn("local.properties", script)
        self.assertNotIn("System.getenv", script)

    def test_should_list_a_custom_source_set_given_an_intermediate_source_set(self):
        self.assertEqual(self.model()["source_dirs"]["customMain"], ["lib/src/customMain/kotlin"])

    def test_should_carry_the_framework_linker_options_of_each_build_type(self):
        framework = self.model()["framework"]
        for linker_options in [framework["linker_opts"], framework["release_linker_opts"]]:
            self.assertIn(["-framework", "Security"], [linker_options[index : index + 2] for index in range(len(linker_options) - 1)])

    def test_should_fail_naming_the_module_and_the_plugin_id_given_a_plugin_jar_that_is_not_on_the_classpath(self):
        self.assertNotEqual(self.broken_export.returncode, 0)
        self.assertIn(":broken", self.broken_export.stderr)
        self.assertIn("fixture.absent.plugin", self.broken_export.stderr)


if __name__ == "__main__":
    unittest.main()
