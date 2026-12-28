from contextlib import redirect_stdout
import io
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
                         GITHUB_STEP_SUMMARY="summary")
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
echo '{{}}' > {RESOLVED}
""")

    def test_resolves_once(self):
        self.resolver("echo resolved")
        self.assertEqual(resolve(), 0)
        self.assertEqual(len(Path("calls").read_text().splitlines()), 1)
        self.assertIn("resolved", Path("fastlane/logs/swift-packages-1.log").read_text())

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


if __name__ == "__main__":
    unittest.main()
