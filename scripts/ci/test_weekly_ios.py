from contextlib import redirect_stdout
import io
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

from resolve_ios_packages import PACKAGES, PINS, RESOLVED, resolve


SCRIPTS = Path(__file__).resolve().parent


class WeeklyIosTest(unittest.TestCase):
    def setUp(self):
        # Failed attempts in these tests must not annotate the CI run as failed.
        self.enterContext(redirect_stdout(io.StringIO()))
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.addCleanup(os.chdir, Path.cwd())
        os.chdir(temp.name)
        env = patch.dict(os.environ, PATH=f"{temp.name}:{os.environ['PATH']}",
                         GITHUB_STEP_SUMMARY="summary")
        env.start()
        self.addCleanup(env.stop)
        PINS.parent.mkdir(parents=True)
        self.pin()

    def pin(self, revision="abc", version="1"):
        PINS.write_text(json.dumps({"pins": [{"identity": "swift", "state": {"revision": revision, "version": version}}]}))

    def command(self, name, body):
        path = Path(name)
        path.write_text("#!/bin/bash\nset -eu\n" + body)
        path.chmod(0o755)

    def resolver(self, first_attempt):
        self.command("xcodebuild", f"""
echo "$@" >> calls
if [ "$(wc -l < calls)" -eq 1 ]; then
  mkdir -p {PACKAGES}
  touch {PACKAGES}/incomplete
  {first_attempt}
else
  test ! -e {PACKAGES}/incomplete
fi
mkdir -p {RESOLVED.parent}
echo '{{"pins":[{{"identity":"swift","state":{{"version":"1","revision":"abc"}}}}]}}' > {RESOLVED}
""")

    def test_resolves_once(self):
        self.resolver("echo resolved")
        self.assertEqual(resolve(), 0)
        self.assertEqual(len(Path("calls").read_text().splitlines()), 1)
        self.assertIn("resolved", Path("fastlane/logs/swift-packages-1.log").read_text())

    def test_starts_each_attempt_from_the_committed_pins(self):
        self.command("xcodebuild", f"""
cat {RESOLVED} >> seen
echo changed > {RESOLVED}
[ "$(wc -l < seen)" -eq 2 ] || exit 74
cp {PINS} {RESOLVED}
""")
        PINS.write_text(PINS.read_text() + "\n")
        self.assertEqual(resolve(), 0)
        self.assertEqual(Path("seen").read_text(), PINS.read_text() * 2)

    def test_rejects_packages_that_differ_from_the_pins(self):
        self.resolver("echo resolved")
        for revision, version in (("def", "1"), ("abc", "2")):
            Path("summary").write_text("")
            Path("calls").write_text("")
            self.pin(revision, version)
            before = PINS.read_text()
            self.assertNotEqual(resolve(), 0)
            self.assertIn("differ from the committed pins: swift", Path("summary").read_text())
            self.assertEqual(len(Path("calls").read_text().splitlines()), 1)
            self.assertEqual(PINS.read_text(), before)

    def test_rejects_a_package_that_only_one_side_has(self):
        self.resolver("echo resolved")
        pins = json.loads(PINS.read_text())["pins"]
        extra = {"identity": "extra", "state": {"revision": "abc", "version": "1"}}
        PINS.write_text(json.dumps({"pins": pins + [extra]}))
        self.assertNotEqual(resolve(), 0)
        self.assertIn("differ from the committed pins: extra", Path("summary").read_text())
        PINS.write_text(json.dumps({"pins": [extra]}))
        self.assertNotEqual(resolve(), 0)
        self.assertIn("differ from the committed pins: extra, swift", Path("summary").read_text())

    def test_rejects_invalid_xcode_pins(self):
        self.command("xcodebuild", f"mkdir -p {RESOLVED.parent}; echo '{{}}' > {RESOLVED}")
        self.assertNotEqual(resolve(), 0)

    def test_rejects_invalid_committed_pins(self):
        self.resolver("echo resolved")
        PINS.write_text('{"pins": []}')
        with self.assertRaises(ValueError):
            resolve()

    def test_retries_null_xcode_revision(self):
        self.resolver(f"""mkdir -p {RESOLVED.parent}
echo '{{"pins":[{{"identity":"swift","state":{{"revision":null}}}}]}}' > {RESOLVED}
exit 0""")
        self.assertEqual(resolve(), 0)
        self.assertIn("invalid Package.resolved", Path("summary").read_text())
        self.assertIn("attempt 2: exit 0", Path("summary").read_text())

    def test_retries_failure_with_clean_packages(self):
        self.resolver("exit 74")
        self.assertEqual(resolve(), 0)
        self.assertIn("-disablePackageRepositoryCache", Path("calls").read_text())
        self.assertIn("exit 74", Path("summary").read_text())

    def test_timeout_stops_children_before_retry(self):
        self.resolver("(sleep 1.5 && touch orphan) & wait")
        self.assertEqual(resolve(timeout=1), 0)
        self.assertIn("timed out", Path("summary").read_text())
        subprocess.run(["sleep", "0.7"], check=True)
        self.assertFalse(Path("orphan").exists())

    def test_stops_after_two_failures(self):
        self.command("xcodebuild", "echo failure; exit 65")
        self.assertEqual(resolve(), 65)
        self.assertEqual(len(Path("summary").read_text().splitlines()), 2)
        self.assertTrue(Path("fastlane/logs/swift-packages-2.log").is_file())

    def test_rejects_missing_pins(self):
        self.command("xcodebuild", f"rm {RESOLVED}")
        self.assertNotEqual(resolve(), 0)

    def test_framework_preparation(self):
        Path("scripts").mkdir()
        hook = Path("scripts/build-kmp-framework.sh")
        hook.write_bytes((SCRIPTS.parent / hook.name).read_bytes())
        self.command("gradlew", 'echo "$@"')
        for archive, config, platform, needs_tags in (
            ("YES", "Release", "iphoneos", False),
            ("YES", "Release", "iphonesimulator", True),
            ("YES", "Debug", "iphoneos", True),
            ("", "Release", "iphoneos", True),
            ("", "Debug", "iphonesimulator", True),
        ):
            with self.subTest(archive=archive, config=config, platform=platform):
                env = dict(os.environ, CONFIGURATION=config, PLATFORM_NAME=platform,
                           ARCHS="arm64", SDK_NAME=platform, BUILT_PRODUCTS_DIR="build",
                           TVMANIAC_DEVICE_ARCHIVE=archive)
                args = subprocess.check_output(["bash", hook], text=True, env=env).split()
                self.assertIn(":ios-framework:embedAndSignAppleFrameworkForXcode", args)
                self.assertEqual(":core:test-tags:embedAndSignAppleFrameworkForXcode" in args, needs_tags)
                self.assertEqual("--profile" in args, not needs_tags)

    def test_paired_snapshot_frameworks(self):
        Path("scripts").mkdir()
        hook = Path("scripts/build-kmp-framework.sh")
        hook.write_bytes((SCRIPTS.parent / hook.name).read_bytes())
        self.command("gradlew", 'echo "$@"')
        products = Path("products")
        products.mkdir()
        sdk = "iphonesimulator27.2"
        env = dict(os.environ, CONFIGURATION="Debug", PLATFORM_NAME="iphonesimulator",
                   ARCHS="arm64", SDK_NAME=sdk, BUILT_PRODUCTS_DIR=str(products.resolve()),
                   SCHEME_NAME="Snapshots", TVMANIAC_REUSE_TEST_FRAMEWORKS="YES",
                   GITHUB_JOB="build-ios")

        def prepare(**changes):
            return subprocess.check_output(["bash", hook], text=True, env={**env, **changes})

        def expect_gradle(**changes):
            args = prepare(**changes).split()
            self.assertIn(":ios-framework:embedAndSignAppleFrameworkForXcode", args)
            self.assertIn(":core:test-tags:embedAndSignAppleFrameworkForXcode", args)
            return args

        required_files = []
        for module, name in (("ios-framework", "TvManiac"), ("core/test-tags", "TvManiacTestTags")):
            path = Path(module, "build/xcode-frameworks/Debug", sdk, f"{name}.framework")
            for file in (name, f"Headers/{name}.h", "Modules/module.modulemap", "Info.plist"):
                (path / file).parent.mkdir(parents=True, exist_ok=True)
                (path / file).write_text("product")
                required_files.append(path / file)
            (products / path.name).symlink_to(path.resolve())

        self.assertEqual(prepare().strip(), "Reusing Kotlin frameworks from the app build for Snapshots")
        self.assertIn("--profile", expect_gradle(SCHEME_NAME="tv-maniac"))
        self.assertIn("--profile", expect_gradle(TVMANIAC_REUSE_TEST_FRAMEWORKS=""))
        self.assertNotIn("--profile", expect_gradle(TVMANIAC_REUSE_TEST_FRAMEWORKS="", GITHUB_JOB=""))
        expect_gradle(CONFIGURATION="Release")
        expect_gradle(PLATFORM_NAME="iphoneos")
        expect_gradle(ARCHS="x86_64")
        expect_gradle(SDK_NAME="iphonesimulator27.1")
        for file in required_files:
            with self.subTest(file=file):
                file.unlink()
                expect_gradle()
                file.touch()
                expect_gradle()
                file.unlink()
                file.mkdir()
                expect_gradle()
                file.rmdir()
                file.write_text("product")
        (products / "TvManiacTestTags.framework").unlink()
        expect_gradle()

    def test_framework_reports_only_link_time(self):
        Path("scripts").mkdir()
        hook = Path("scripts/build-kmp-framework.sh")
        hook.write_bytes((SCRIPTS.parent / hook.name).read_bytes())
        self.command("gradlew", """
[[ " $* " == *" --profile "* ]]
mkdir -p build/reports/profile
cat > build/reports/profile/profile-1.html <<EOF
<td class="indentPath">:ios-framework:linkReleaseFrameworkIosArm64</td>
<td class="numeric">${LINK_TIME:-1m12.050s}</td>
</tr>
<tr>
<td class="indentPath">:another:task</td>
<td class="numeric">2m4s</td>
<td>private metadata</td>
EOF
""")
        env = dict(os.environ, BUILD_TYPE="dev", CONFIGURATION="Release", PLATFORM_NAME="iphoneos",
                   ARCHS="arm64", SDK_NAME="iphoneos", BUILT_PRODUCTS_DIR="build",
                   TVMANIAC_DEVICE_ARCHIVE="YES")
        subprocess.run(["bash", hook], env=env, check=True)
        report = Path("summary").read_text()
        self.assertIn("Kotlin/Native release link: 1m12.050s", report)
        self.assertNotIn("private metadata", report)
        Path("summary").write_text("")
        subprocess.run(["bash", hook], env=dict(env, LINK_TIME="N/A"), check=True)
        self.assertNotIn("release link", Path("summary").read_text())


if __name__ == "__main__":
    unittest.main()
