from contextlib import redirect_stdout
import io
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

from resolve_ios_packages import PACKAGES, RESOLVED, resolve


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
                         GITHUB_STEP_SUMMARY="summary", GITHUB_REPOSITORY="owner/repo",
                         GITHUB_SHA="candidate")
        env.start()
        self.addCleanup(env.stop)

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

    def test_reports_drift_without_rewriting_pins(self):
        self.resolver("echo resolved")
        reference = Path("bazel/spm/Package.resolved")
        reference.parent.mkdir(parents=True)
        for revision, version, message in (
            ("abc", "1", "match Bazel"),
            ("def", "1", "differences from Bazel: swift"),
            ("abc", "2", "differences from Bazel: swift"),
        ):
            Path("summary").write_text("")
            data = json.dumps({"pins": [{"identity": "swift", "state": {"revision": revision, "version": version}}]})
            reference.write_text(data)
            self.assertEqual(resolve(), 0)
            self.assertIn(message, Path("summary").read_text())
            self.assertEqual(reference.read_text(), data)

    def test_rejects_invalid_xcode_pins(self):
        self.command("xcodebuild", f"mkdir -p {RESOLVED.parent}; echo '{{}}' > {RESOLVED}")
        self.assertNotEqual(resolve(), 0)

    def test_malformed_bazel_pins_are_informational(self):
        self.resolver("echo resolved")
        reference = Path("bazel/spm/Package.resolved")
        reference.parent.mkdir(parents=True)
        for pin in ({"identity": 3, "state": {"revision": "abc"}},
                    {"identity": "swift", "state": None}):
            Path("summary").write_text("")
            reference.write_text(json.dumps({"pins": [pin]}))
            self.assertEqual(resolve(), 0)
            self.assertIn("comparison unavailable", Path("summary").read_text())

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
        self.command("xcodebuild", "exit 0")
        self.assertNotEqual(resolve(), 0)

    def test_framework_preparation(self):
        Path("scripts").mkdir()
        hook = Path("scripts/build-kmp-framework.sh")
        hook.write_bytes((SCRIPTS.parent / hook.name).read_bytes())
        self.command("gradlew", 'echo "$@"')
        for archive, config, platform, verification, needs_tags in (
            ("YES", "Release", "iphoneos", "YES", False),
            ("YES", "Release", "iphoneos", "", False),
            ("YES", "Release", "iphonesimulator", "", True),
            ("YES", "Debug", "iphoneos", "", True),
            ("", "Release", "iphoneos", "", True),
            ("", "Debug", "iphonesimulator", "", True),
        ):
            with self.subTest(archive=archive, config=config, platform=platform, verification=verification):
                env = dict(os.environ, CONFIGURATION=config, PLATFORM_NAME=platform,
                           ARCHS="arm64", SDK_NAME=platform, BUILT_PRODUCTS_DIR="build",
                           TVMANIAC_DEVICE_ARCHIVE=archive, TVMANIAC_BUILD_ONLY=verification)
                args = subprocess.check_output(["bash", hook], text=True, env=env).split()
                self.assertIn(":ios-framework:embedAndSignAppleFrameworkForXcode", args)
                self.assertEqual(":core:test-tags:embedAndSignAppleFrameworkForXcode" in args, needs_tags)
                self.assertEqual("--no-scan" in args, verification == "YES")
                self.assertEqual("--profile" in args, verification == "YES")

    def test_framework_reports_only_link_time(self):
        Path("scripts").mkdir()
        hook = Path("scripts/build-kmp-framework.sh")
        hook.write_bytes((SCRIPTS.parent / hook.name).read_bytes())
        self.command("gradlew", """
[[ " $* " == *" --profile "* ]]
mkdir -p build/reports/profile
cat > build/reports/profile/profile-1.html <<'EOF'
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
                   TVMANIAC_DEVICE_ARCHIVE="YES", TVMANIAC_BUILD_ONLY="YES")
        subprocess.run(["bash", hook], env=env, check=True)
        report = Path("summary").read_text()
        self.assertIn("Kotlin/Native release link: 1m12.050s", report)
        self.assertNotIn("private metadata", report)
        Path("summary").write_text("")
        subprocess.run(["bash", hook], env=dict(env, LINK_TIME="N/A"), check=True)
        self.assertNotIn("release link", Path("summary").read_text())

    def delivery(self, body):
        self.command("gh", body)
        return subprocess.run(["bash", SCRIPTS / "check-ios-delivery.sh"],
                              text=True, capture_output=True, check=True).stdout.strip()

    def test_no_previous_delivery(self):
        self.assertEqual(self.delivery("exit 0"), "should_run=true")

    def test_build_only_does_not_skip_delivery(self):
        self.assertEqual(self.delivery("""
case "$*" in
  *head_sha=candidate*) echo 1 ;;
  */1/jobs*) echo false ;;
  *) exit 2 ;;
esac"""), "should_run=true")

    def test_skips_after_actual_delivery_even_with_a_newer_check(self):
        self.assertEqual(self.delivery("""
case "$*" in
  *head_sha=candidate*) echo 2; echo 1 ;;
  */2/jobs*) echo false ;;
  */1/jobs*) echo true ;;
  *) exit 2 ;;
esac"""), "should_run=false")

    def test_skips_after_delivery_even_if_the_report_failed(self):
        self.assertEqual(self.delivery("""
case "$*" in
  *status=completed*) echo 1 ;;
  */1/jobs*) echo true ;;
  *) exit 2 ;;
esac"""), "should_run=false")

    def test_does_not_publish_if_delivery_lookup_fails(self):
        with self.assertRaises(subprocess.CalledProcessError):
            self.delivery("exit 1")


if __name__ == "__main__":
    unittest.main()
