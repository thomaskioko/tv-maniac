import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

TOOLS = Path(__file__).parent
TESTDATA = TOOLS / "testdata" / "swift"
GENERATOR = TOOLS / "generate_swift_build_files.py"

sys.path.insert(0, str(TOOLS))
import generate_swift_build_files

CHANGED_SENTRY_MANIFEST = TESTDATA / "sentry-cocoa-Package.swift.fixture"


def copy_tree(source, destination):
    for path in sorted(source.rglob("*")):
        if path.is_file():
            relative = path.relative_to(source)
            target = destination / (relative.with_suffix("") if relative.suffix == ".fixture" else relative)
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, target)


class GenerateSwiftBuildFilesTest(unittest.TestCase):
    def setUp(self):
        scratch = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, scratch, ignore_errors=True)
        self.root = scratch / "root"
        self.models = scratch / "models"
        self.root.mkdir()
        self.models.mkdir()
        copy_tree(TESTDATA / "tree", self.root)
        for model in (TESTDATA / "models").glob("*.json"):
            shutil.copyfile(model, self.models / model.name)
        self.resolved = scratch / "resolved.json"
        shutil.copyfile(self.root / "bazel/spm/Package.resolved", self.resolved)
        self.swift = scratch / "swift"
        shutil.copyfile(TESTDATA / "fake_swift.sh", self.swift)
        self.swift.chmod(0o755)
        self.environment = dict(
            os.environ,
            FAKE_SWIFT_MODELS=str(self.models),
            FAKE_SWIFT_RESOLVED=str(self.resolved),
            FAKE_SWIFT_SENTRY_MANIFEST=str(CHANGED_SENTRY_MANIFEST),
        )
        self.write_lock()
        self.git("init", "-q")
        self.git("add", "-A")

    def write_lock(self):
        digest = hashlib.sha256((self.root / "bazel/spm/Package.resolved").read_bytes()).hexdigest()
        lines = ["REPO_MAPPING:rules_swift_package_manager+,bazel_tools bazel_tools", "FILE:@@//bazel/spm/Package.resolved " + digest]
        (self.root / "MODULE.bazel.lock").write_text(json.dumps({"recordedInputs": lines}, indent=2))

    def git(self, *arguments):
        subprocess.run(["git", *arguments], cwd=self.root, check=True, capture_output=True)

    def generate(self, *arguments):
        return subprocess.run(
            [sys.executable, str(GENERATOR), "--root", str(self.root), "--swift", str(self.swift), *arguments],
            capture_output=True,
            text=True,
            env=self.environment,
        )

    def generate_full(self):
        result = self.generate()
        self.assertEqual(result.returncode, 0, result.stderr)

    def edit_model(self, package, edit):
        path = self.models / (package + ".json")
        model = json.loads(path.read_text())
        edit(model)
        path.write_text(json.dumps(model))

    def edit_resolved(self, edit, path=None, refresh_lock=True):
        path = path or self.root / "bazel/spm/Package.resolved"
        resolved = json.loads(path.read_text())
        edit(resolved)
        path.write_text(json.dumps(resolved))
        if refresh_lock:
            self.write_lock()

    def set_pin(self, identity, version, path=None, refresh_lock=True):
        def edit(resolved):
            for pin in resolved["pins"]:
                if pin["identity"] == identity:
                    pin["state"]["version"] = version

        self.edit_resolved(edit, path, refresh_lock)

    def set_requirement(self, package, identity, requirement):
        def edit(model):
            for dependency in model["dependencies"]:
                source = dependency.get("sourceControl")
                if source and source[0]["identity"] == identity:
                    source[0]["requirement"] = requirement

        self.edit_model(package, edit)

    def check_pin_against_from_requirement(self, lower_bound, pinned):
        self.generate_full()
        upper_bound = "%d.0.0" % (int(lower_bound.split(".")[0]) + 1)
        self.set_requirement("Gamma", "appauth-ios", {"range": [{"lowerBound": lower_bound, "upperBound": upper_bound}]})
        self.set_pin("appauth-ios", pinned)
        self.generate()
        return self.generate("--check")

    def declare_zeta(self, model):
        model["dependencies"].append({"fileSystem": [{"identity": "zeta", "path": "/work/zeta"}]})

    def assert_matches_expected(self, relative, expected_name=None):
        expected = (TESTDATA / "expected" / ((expected_name or relative) + ".expected")).read_text()
        self.assertEqual((self.root / relative).read_text(), expected)

    def assert_names_only_the_lockfile_update(self, result):
        self.assertIn("MODULE.bazel.lock", result.stderr)
        self.assertIn("bazel mod deps --lockfile_mode=update", result.stderr)
        self.assertNotIn("--resolve", result.stderr)

    def assert_fails_naming(self, result, *messages):
        self.assertEqual(result.returncode, 1, result.stdout)
        self.assertEqual(len(result.stderr.strip().splitlines()), 1, result.stderr)
        for message in messages:
            self.assertIn(message, result.stderr)

    def test_should_write_deps_framework_import_and_snapshot_data_given_a_package_with_a_test_target(self):
        self.generate_full()
        self.assert_matches_expected("ios/Packages/Alpha/BUILD.bazel")

    def test_should_write_resources_and_the_test_tags_import_given_a_package_with_process_resources(self):
        self.generate_full()
        self.assert_matches_expected("ios/Packages/Beta/BUILD.bazel")

    def test_should_write_remote_products_and_test_resources_given_a_package_with_remote_dependencies(self):
        self.generate_full()
        self.assert_matches_expected("ios/Packages/Gamma/BUILD.bazel")

    def test_should_write_testonly_and_the_target_path_given_a_target_that_imports_xctest(self):
        self.generate_full()
        self.assert_matches_expected("ios/Packages/Support/BUILD.bazel")

    def test_should_write_the_snapshot_suite_and_bundle_given_the_testables_of_the_scheme(self):
        self.generate_full()
        self.assert_matches_expected("ios/Packages/BUILD.bazel")

    def test_should_write_one_line_for_each_remote_package_given_manifests_that_share_one(self):
        self.generate_full()
        self.assert_matches_expected("bazel/spm/Package.swift")

    def test_should_write_the_sentry_include_given_the_version_and_the_committed_checksum(self):
        self.generate_full()
        self.assert_matches_expected("bazel/spm/sentry.MODULE.bazel")

    def test_should_skip_a_package_given_a_folder_that_git_does_not_track(self):
        untracked = self.root / "ios/Packages/Library"
        untracked.mkdir()
        (untracked / "Package.swift").write_text("// swift-tools-version: 6.2\n")

        self.generate_full()

        self.assertFalse((untracked / "BUILD.bazel").exists())

    def test_should_exit_one_naming_the_package_given_a_resource_rule_other_than_process(self):
        def edit(model):
            model["targets"][0]["resources"][0]["rule"] = {"copy": {}}

        self.edit_model("Beta", edit)

        self.assert_fails_naming(self.generate(), "Beta", "Resources/Fonts", "process")

    def test_should_exit_one_naming_the_package_given_an_unknown_dependency(self):
        def edit(model):
            model["targets"][0]["dependencies"].append({"byName": ["Missing", None]})

        self.edit_model("Alpha", edit)

        self.assert_fails_naming(self.generate(), "Alpha", "Missing")

    def test_should_exit_one_naming_the_package_given_a_product_of_a_package_that_is_not_a_dependency(self):
        def edit(model):
            model["targets"][0]["dependencies"].append({"product": ["Lost", "Lost", None, None]})

        self.edit_model("Alpha", edit)

        self.assert_fails_naming(self.generate(), "Alpha", "Lost")

    def test_should_exit_one_naming_the_package_given_a_manifest_that_swift_refuses(self):
        (self.models / "Beta.json").unlink()

        self.assert_fails_naming(self.generate(), "Beta", "dump-package")

    def test_should_exit_one_naming_the_folder_given_a_target_folder_that_is_missing(self):
        shutil.rmtree(self.root / "ios/Packages/Gamma/Tests/GammaTests")

        self.assert_fails_naming(self.generate(), "GammaTests", "Tests/GammaTests")

    def test_should_exit_one_naming_both_packages_given_different_requirements_for_one_remote(self):
        self.set_requirement("Gamma", "nuke", {"exact": ["12.10.0"]})

        self.assert_fails_naming(self.generate(), "nuke", "Alpha", "Gamma")

    def test_should_exit_one_naming_the_package_given_a_requirement_other_than_exact_or_from(self):
        self.set_requirement("Support", "swift-snapshot-testing", {"branch": ["main"]})

        self.assert_fails_naming(self.generate(), "Support", "swift-snapshot-testing", "exact", "from")

    def test_should_exit_one_naming_the_package_given_a_dependency_that_is_not_a_path_or_a_url(self):
        def edit(model):
            model["dependencies"].append({"registry": [{"identity": "scope.name"}]})

        self.edit_model("Support", edit)

        self.assert_fails_naming(self.generate(), "Support", "registry")

    def test_should_exit_one_naming_the_testable_given_a_scheme_entry_that_no_package_has(self):
        scheme = self.root / "ios/tv-maniac.xcodeproj/xcshareddata/xcschemes/Snapshots.xcscheme"
        scheme.write_text(scheme.read_text().replace('BlueprintName = "GammaTests"', 'BlueprintName = "GoneTests"'))

        self.assert_fails_naming(self.generate(), "GoneTests", "Snapshots.xcscheme")

    def test_should_exit_one_given_a_sentry_requirement_that_is_not_exact(self):
        self.set_requirement("Gamma", "sentry-cocoa", {"range": [{"lowerBound": "9.30.2", "upperBound": "10.0.0"}]})

        self.assert_fails_naming(self.generate(), "sentry-cocoa", "exact")

    def test_should_exit_one_given_manifests_without_sentry(self):
        def edit(model):
            model["dependencies"] = [dependency for dependency in model["dependencies"] if "sentry-cocoa" not in json.dumps(dependency)]
            model["targets"][0]["dependencies"] = [dep for dep in model["targets"][0]["dependencies"] if "Sentry" not in json.dumps(dep)]

        self.edit_model("Gamma", edit)

        self.assert_fails_naming(self.generate(), "sentry-cocoa")

    def test_should_exit_one_naming_resolve_given_a_sentry_version_that_the_include_does_not_have(self):
        self.set_requirement("Gamma", "sentry-cocoa", {"exact": ["9.31.0"]})

        self.assert_fails_naming(self.generate(), "9.31.0", "--resolve")

    def test_should_exit_one_given_resolve_off_macos(self):
        with mock.patch("platform.system", return_value="Linux"), mock.patch("sys.stderr") as stderr:
            code = generate_swift_build_files.main(["--root", str(self.root), "--swift", str(self.swift), "--resolve"])

        self.assertEqual(code, 1)
        self.assertIn("macOS", "".join(call.args[0] for call in stderr.write.call_args_list))

    def test_should_write_the_pins_and_the_sentry_checksum_of_the_checkout_given_resolve(self):
        self.set_requirement("Gamma", "sentry-cocoa", {"exact": ["9.31.0"]})
        self.set_pin("sentry-cocoa", "9.31.0", self.resolved)
        (self.root / "bazel/spm/Package.resolved").unlink()

        with mock.patch("platform.system", return_value="Darwin"), mock.patch.dict(os.environ, self.environment), mock.patch("sys.stdout"):
            code = generate_swift_build_files.main(["--root", str(self.root), "--swift", str(self.swift), "--resolve"])

        self.assertEqual(code, 0)
        self.assert_matches_expected("bazel/spm/sentry.MODULE.bazel", "bazel/spm/sentry.MODULE.bazel.resolved")
        self.assertIn("9.31.0", (self.root / "bazel/spm/Package.resolved").read_text())
        self.assertIn('exact: "9.31.0"', (self.root / "bazel/spm/Package.swift").read_text())

    def test_should_exit_zero_given_check_and_no_difference(self):
        self.generate_full()

        result = self.generate("--check")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stderr, "")

    def test_should_write_nothing_and_name_the_files_given_check_and_differing_outputs(self):
        self.generate_full()
        (self.root / "ios/Packages/Alpha/BUILD.bazel").write_text("changed\n")
        (self.root / "bazel/spm/Package.swift").unlink()
        before = {path: (path.read_text(), path.stat().st_mtime_ns) for path in self.root.rglob("*") if path.is_file() and ".git/" not in path.as_posix()}

        result = self.generate("--check")

        after = {path: (path.read_text(), path.stat().st_mtime_ns) for path in self.root.rglob("*") if path.is_file() and ".git/" not in path.as_posix()}
        self.assertEqual(result.returncode, 1)
        self.assertIn("ios/Packages/Alpha/BUILD.bazel", result.stderr)
        self.assertIn("bazel/spm/Package.swift", result.stderr)
        self.assertNotIn("ios/Packages/Beta/BUILD.bazel", result.stderr)
        self.assertEqual(after, before)

    def test_should_exit_one_given_check_and_a_changed_dependency_of_a_manifest(self):
        self.generate_full()
        self.set_requirement("Alpha", "nuke", {"exact": ["12.10.0"]})
        self.set_requirement("Gamma", "nuke", {"exact": ["12.10.0"]})

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("bazel/spm/Package.swift", result.stderr)
        self.assertIn("nuke", result.stderr)

    def test_should_exit_one_naming_the_pin_given_an_exact_requirement_that_differs_from_its_pin(self):
        self.generate_full()
        self.set_pin("nuke", "12.9.1")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("nuke", result.stderr)
        self.assertIn("12.9.0", result.stderr)
        self.assertIn("12.9.1", result.stderr)

    def test_should_exit_one_naming_the_pin_given_a_from_requirement_above_its_pin(self):
        self.generate_full()
        self.set_pin("appauth-ios", "3.0.9")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_one_naming_the_pin_given_a_from_requirement_and_a_pin_of_another_major(self):
        self.generate_full()
        self.set_pin("appauth-ios", "4.0.0")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_zero_given_a_from_requirement_and_a_pin_of_the_same_major_that_is_higher(self):
        self.generate_full()
        self.set_pin("appauth-ios", "3.9.9")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_zero_given_a_from_requirement_and_a_pin_that_equals_it(self):
        self.generate_full()
        self.set_pin("appauth-ios", "3.1.0")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_one_naming_the_remote_given_no_pin(self):
        self.generate_full()
        self.edit_resolved(lambda resolved: resolved["pins"].remove(next(pin for pin in resolved["pins"] if pin["identity"] == "firebase-ios-sdk")))

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("firebase-ios-sdk", result.stderr)

    def test_should_exit_one_naming_the_remote_given_a_pin_without_a_version(self):
        self.generate_full()
        self.edit_resolved(lambda resolved: next(pin for pin in resolved["pins"] if pin["identity"] == "remote")["state"].pop("version"))

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("remote", result.stderr)

    def test_should_exit_one_naming_resolve_given_no_package_resolved(self):
        self.generate_full()
        (self.root / "bazel/spm/Package.resolved").unlink()

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("Package.resolved", result.stderr)
        self.assertIn("--resolve", result.stderr)

    def test_should_exit_one_given_a_root_that_is_not_a_git_repository(self):
        shutil.rmtree(self.root / ".git")
        outside = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, outside, ignore_errors=True)
        shutil.move(str(self.root), str(outside / "root"))
        self.root = outside / "root"

        self.assert_fails_naming(self.generate(), "git ls-files failed")

    def test_should_exit_one_given_resolve_when_swift_package_resolve_fails(self):
        self.environment["FAKE_SWIFT_RESOLVE_FAILS"] = "1"

        with mock.patch("platform.system", return_value="Darwin"), mock.patch.dict(os.environ, self.environment), mock.patch("sys.stderr") as stderr:
            code = generate_swift_build_files.main(["--root", str(self.root), "--swift", str(self.swift), "--resolve"])

        written = "".join(call.args[0] for call in stderr.write.call_args_list)
        self.assertEqual(code, 1)
        self.assertEqual(len(written.strip().splitlines()), 1, written)
        self.assertIn("swift package resolve failed", written)

    def test_should_exit_one_given_resolve_and_a_sentry_manifest_without_the_static_binary_target(self):
        manifest = self.root.parent / "sentry-manifest"
        manifest.write_text('.binaryTarget(name: "Sentry-Dynamic", url: "https://example.com/Sentry-Dynamic.xcframework.zip", checksum: "00")\n')
        self.environment["FAKE_SWIFT_SENTRY_MANIFEST"] = str(manifest)

        with mock.patch("platform.system", return_value="Darwin"), mock.patch.dict(os.environ, self.environment), mock.patch("sys.stderr") as stderr:
            code = generate_swift_build_files.main(["--root", str(self.root), "--swift", str(self.swift), "--resolve"])

        written = "".join(call.args[0] for call in stderr.write.call_args_list)
        self.assertEqual(code, 1)
        self.assertEqual(len(written.strip().splitlines()), 1, written)
        self.assertIn("Sentry.xcframework.zip", written)

    def test_should_exit_one_naming_the_package_given_a_local_product_that_its_manifest_does_not_declare(self):
        def edit(model):
            model["dependencies"] = [dependency for dependency in model["dependencies"] if "beta" not in json.dumps(dependency)]

        self.edit_model("Alpha", edit)

        self.assert_fails_naming(self.generate(), "Alpha", "Beta")

    def test_should_exit_one_naming_the_package_given_a_remote_product_that_its_manifest_does_not_declare(self):
        def edit(model):
            model["targets"][0]["dependencies"].append({"product": ["SnapshotTesting", "swift-snapshot-testing", None, None]})

        self.edit_model("Alpha", edit)

        self.assert_fails_naming(self.generate(), "Alpha", "swift-snapshot-testing")

    def test_should_exit_one_naming_the_pin_given_a_from_requirement_and_a_prerelease_of_it(self):
        self.generate_full()
        self.set_pin("appauth-ios", "3.1.0-beta.1")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_one_with_one_line_given_a_pinned_version_that_is_not_three_numbers(self):
        self.generate_full()
        self.set_pin("appauth-ios", "3.1")

        self.assert_fails_naming(self.generate("--check"), "3.1", "appauth-ios")

    def test_should_exit_one_with_one_line_given_a_from_requirement_that_is_not_three_numbers(self):
        self.set_requirement("Gamma", "appauth-ios", {"range": [{"lowerBound": "3.1", "upperBound": "4.0.0"}]})

        self.assert_fails_naming(self.generate(), "3.1", "appauth-ios")

    def test_should_exit_one_naming_the_lockfile_given_a_package_resolved_that_it_does_not_record(self):
        self.generate_full()
        self.set_pin("appauth-ios", "3.2.1", refresh_lock=False)

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assert_names_only_the_lockfile_update(result)

    def test_should_exit_one_naming_the_lockfile_given_no_entry_for_package_resolved(self):
        self.generate_full()
        (self.root / "MODULE.bazel.lock").write_text("{}")

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assert_names_only_the_lockfile_update(result)

    def test_should_exit_one_naming_the_lockfile_given_no_lockfile(self):
        self.generate_full()
        (self.root / "MODULE.bazel.lock").unlink()

        result = self.generate("--check")

        self.assertEqual(result.returncode, 1)
        self.assert_names_only_the_lockfile_update(result)

    def test_should_exit_zero_given_a_prerelease_requirement_and_a_pin_with_a_higher_number(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.2", "3.1.0-beta.10")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_one_naming_the_pin_given_a_prerelease_requirement_and_a_pin_with_a_lower_number(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.10", "3.1.0-beta.2")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_one_naming_the_pin_given_a_pin_with_a_number_where_the_requirement_has_a_name(self):
        result = self.check_pin_against_from_requirement("1.0.0-10a", "1.0.0-5")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_zero_given_a_pin_with_a_name_where_the_requirement_has_a_number(self):
        result = self.check_pin_against_from_requirement("1.0.0-5", "1.0.0-10a")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_zero_given_a_pin_with_one_more_identifier_than_the_requirement(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta", "3.1.0-beta.1")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_one_naming_the_pin_given_a_pin_with_one_identifier_fewer_than_the_requirement(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.1", "3.1.0-beta")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_zero_given_a_pin_that_differs_from_the_requirement_only_in_build_metadata(self):
        result = self.check_pin_against_from_requirement("3.1.0+build.9", "3.1.0+build.10")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_zero_given_a_pin_with_a_larger_number_and_one_more_identifier_than_the_requirement(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.2", "3.1.0-beta.10.1")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_one_naming_the_pin_given_a_pin_with_a_smaller_number_and_one_identifier_fewer_than_the_requirement(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.10.1", "3.1.0-beta.2")

        self.assertEqual(result.returncode, 1)
        self.assertIn("appauth-ios", result.stderr)

    def test_should_exit_zero_given_a_pin_with_a_larger_number_and_one_identifier_fewer_than_the_requirement(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.2.1", "3.1.0-beta.10")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_exit_zero_given_a_pin_with_a_larger_number_and_other_build_metadata_than_the_requirement(self):
        result = self.check_pin_against_from_requirement("3.1.0-beta.9+build.10", "3.1.0-beta.10+build.9")

        self.assertEqual(result.returncode, 0, result.stderr)

    def test_should_write_the_declared_package_given_an_unrelated_package_that_exports_the_same_product(self):
        self.generate_full()

        self.assert_matches_expected("ios/Packages/Alpha/BUILD.bazel")
        self.assert_matches_expected("ios/Packages/Zeta/BUILD.bazel")

    def test_should_exit_one_naming_both_packages_given_two_declared_packages_that_export_a_product(self):
        def share(model):
            model["products"].append({"name": "Shared", "targets": [model["name"]], "type": {"library": ["automatic"]}})

        def edit(model):
            self.declare_zeta(model)
            for target in model["targets"]:
                target["dependencies"] = [
                    {"byName": ["Shared", None]} if dependency == {"byName": ["Beta", None]} else dependency for dependency in target["dependencies"]
                ]

        self.edit_model("Beta", share)
        self.edit_model("Zeta", share)
        self.edit_model("Alpha", edit)

        self.assert_fails_naming(self.generate(), "Alpha", "Shared", "Beta", "Zeta")

    def test_should_write_the_package_that_a_product_dependency_names_given_two_declared_packages_that_export_it(self):
        def edit(model):
            self.declare_zeta(model)
            for target in model["targets"]:
                target["dependencies"] = [
                    {"product": ["Beta", "Zeta", None, None]} if dependency == {"byName": ["Beta", None]} else dependency
                    for dependency in target["dependencies"]
                ]

        self.edit_model("Alpha", edit)

        self.generate_full()

        written = (self.root / "ios/Packages/Alpha/BUILD.bazel").read_text()
        self.assertIn('"//ios/Packages/Zeta",', written)
        self.assertNotIn("//ios/Packages/Beta", written)

    def test_should_exit_one_naming_the_package_given_a_product_dependency_that_its_package_does_not_export(self):
        def edit(model):
            model["targets"][0]["dependencies"].append({"product": ["Missing", "Beta", None, None]})

        self.edit_model("Alpha", edit)

        self.assert_fails_naming(self.generate(), "Alpha", "Missing", "Beta")


if __name__ == "__main__":
    unittest.main()
