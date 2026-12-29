import gzip
import importlib.util
import json
import os
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch


def load_script(name):
    spec = importlib.util.spec_from_file_location(name, Path(__file__).with_name(name + ".py"))
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


benchmark = load_script("benchmark-apk")
profiles = load_script("android-profile-data")
trial = load_script("check-profile-trial")
BADGING = """package: name='com.thomaskioko.tvmaniac.benchmark' compileSdkVersion='37'
sdkVersion:'29'
targetSdkVersion:'37'
uses-permission: name='android.permission.QUERY_ALL_PACKAGES'
native-code: 'x86_64'
"""


class AndroidBuildProfileTest(unittest.TestCase):
    def test_should_count_individual_gradle_tasks_without_project_totals_or_names(self):
        html = """
        <td>:private</td><td class="numeric">1m5.2s</td>
        <td class="indentPath">:private:compileReleaseKotlin</td><td class="numeric">1m2.2s</td>
        <td class="indentPath">:private:compileAndroidMain</td><td class="numeric">3s</td>
        <td class="indentPath">:app:kspReleaseKotlin</td><td class="numeric">0.5s</td>
        """
        self.assertEqual(profiles.gradle_profile(html), {"work": {
            "Kotlin compilation": {"count": 2, "seconds": 65.2},
            "KSP": {"count": 1, "seconds": 0.5},
        }})
        with self.assertRaises(ValueError):
            profiles.gradle_profile("<table></table>")

    @patch.dict(os.environ, WORKER_MEMORY_MB="6144")
    def test_should_exclude_cached_actions_and_private_labels_and_count_worker_evictions(self):
        pools = [{"mnemonic": "KotlinCompile", "createdCount": "1", "aliveCount": "1"}]
        metrics = {"workerPoolMetrics": {"workerPoolStats": pools},
                   "actionSummary": {"actionData": [{"mnemonic": "KotlinCompile"}]}}
        action = dict(cat="action processing", name="private path", args={"mnemonic": "KotlinCompile"},
                      ph="X", ts=0, dur=2000000, pid=1, tid=1)
        acquired = dict(cat="action count (local)", name="Resources acquired", ph="X", ts=1, pid=1, tid=1)
        with tempfile.TemporaryDirectory() as directory:
            folder = Path(directory)
            (folder / "bazel.json").write_text(json.dumps({"buildMetrics": metrics}))
            (folder / "bazel.log").write_text(
                "INFO: Created new non-sandboxed singleplex KotlinCompile worker (id 1, key hash 11)\n"
                "INFO: Destroying KotlinCompile worker (id 1, key hash 11) with cause: PENDING_KILL_DUE_TO_MEMORY_PRESSURE\n"
                "INFO: Created new non-sandboxed singleplex KotlinCompile worker (id 2, key hash 11)\n"
                "INFO: Created new non-sandboxed multiplex DexBuilder multiplex-worker (id 3, key hash 22)\n"
                "INFO: Destroying DexBuilder multiplex-worker (id 3, key hash 22) with cause: INTERRUPTED\n"
            )
            with gzip.open(folder / "benchmark.json.gz", "wt") as handle:
                json.dump({"traceEvents": [action, acquired, dict(action, tid=2)]}, handle)
            self.assertEqual(profiles.bazel_profile(folder), {
                "work": {"Kotlin compilation": {"count": 1, "seconds": 2}},
                "workers": {"Kotlin compilation": {"created": 2, "evicted": 1},
                            "DEX and desugaring": {"created": 1, "evicted": 0}},
                "workerMemoryMB": 6144,
            })


class BenchmarkTest(unittest.TestCase):
    @patch.dict(os.environ, CACHE_RUN="123", GITHUB_REPOSITORY="owner/repo",
                GITHUB_REF="refs/heads/trial", GITHUB_SHA="current")
    def test_should_only_reuse_outputs_from_a_successful_earlier_run_on_this_branch(self):
        run = dict(path=".github/workflows/baseline-profile.yml", head_sha="prior", head_branch="trial",
                   head_repository={"full_name": "owner/repo"}, event="workflow_dispatch", conclusion="success", run_attempt=2)
        step = dict(name="Save verified benchmark outputs", conclusion="success")
        jobs = [dict(name=prefix + "baseline-profile-benchmark-apk", steps=[step]) for prefix in ("", "bazel-")]
        results = {"actions/runs/123": run, "compare/prior...current": {"status": "ahead"},
                   "actions/runs/123/attempts/2/jobs": {"jobs": jobs}}
        self.assertEqual(benchmark.cache_source(results.__getitem__),
                         dict(cacheRun="123", cacheAttempt=2, cacheCommit="prior"))
        for change in (dict(head_sha="current"), dict(head_branch="other"), dict(event="pull_request"),
                       dict(conclusion="failure"), dict(head_repository={"full_name": "fork/repo"}), dict(path="other")):
            with self.subTest(change=change), self.assertRaises(ValueError):
                benchmark.cache_source(lambda path: {**run, **change})
        jobs.pop()
        with self.assertRaisesRegex(ValueError, "both tools"):
            benchmark.cache_source(results.__getitem__)
        results["compare/prior...current"]["status"] = "diverged"
        with self.assertRaisesRegex(ValueError, "earlier commit"):
            benchmark.cache_source(results.__getitem__)
        with patch.dict(os.environ, CACHE_RUN="../42"), self.assertRaisesRegex(ValueError, "numeric"):
            benchmark.cache_source(results.__getitem__)

    def test_should_count_task_outcomes_given_cached_tasks(self):
        log = "> Task :compileKotlin FROM-CACHE\n> Task :packageApk\nBUILD SUCCESSFUL\n"
        self.assertEqual(benchmark.gradle_values(log), {"gradleTasks": 2, "gradleFromCache": 1})
        with self.assertRaises(ValueError):
            benchmark.gradle_values("")

    def test_should_separate_cache_hits_given_bazel_actions(self):
        metrics = {"actionSummary": {"runnerCount": [
            {"name": "disk cache hit", "count": 7}, {"name": "sandbox", "execKind": "Local", "count": 12},
        ]}, "timingMetrics": {"criticalPathTime": "1.7s", "analysisPhaseTimeInMs": "2599", "executionPhaseTimeInMs": "4500"}}
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "events.json"
            path.write_text(json.dumps({"buildMetrics": metrics}))
            log = "INFO: 15 processes: 1,234 action cache hit, 7 disk cache hit, 12 processwrapper-sandbox."
            self.assertEqual(benchmark.bazel_values(path, log), {
                "cacheHits": 7, "actions": 12, "criticalPathSeconds": 1.7, "actionCacheHits": 1234,
                "analysisSeconds": 2.6, "executionSeconds": 4.5,
            })
            self.assertEqual(benchmark.bazel_values(path, "")["actionCacheHits"], 0)

    def test_should_reject_unreused_outputs_or_the_seed_apk_given_a_restored_cache(self):
        with tempfile.TemporaryDirectory() as folder:
            apk = Path(folder) / "benchmark.apk"
            with zipfile.ZipFile(apk, "w") as package:
                package.writestr("classes.dex", b"BaselineProfileGenerator;")
            for tool, name in (("gradle", "gradleFromCache"), ("bazel", "cacheHits")):
                with self.assertRaisesRegex(ValueError, "reused no"):
                    benchmark.check_cache(tool, {name: 0}, apk)
                benchmark.check_cache(tool, {name: 1}, apk)
            with zipfile.ZipFile(apk, "a") as package:
                package.writestr("classes2.dex", b"BenchmarkCacheSeed;")
            with self.assertRaisesRegex(ValueError, "seed class"):
                benchmark.check_cache("bazel", {"cacheHits": 7}, apk)

    def test_should_reject_an_apk_given_different_native_libraries_or_permissions(self):
        self.assertIn("QUERY_ALL_PACKAGES", benchmark.check_apk(BADGING))
        for invalid in ("x86_64", "QUERY_ALL_PACKAGES", "targetSdkVersion", "tvmaniac"):
            with self.assertRaises(ValueError):
                benchmark.check_apk(BADGING.replace(invalid, "other"))

    def test_should_read_the_versions_of_each_build_system(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for name, text in {
                "gradle/gradle-daemon-jvm.properties": "#generated\ntoolchainVendor=AZUL\ntoolchainVersion=21\n",
                "gradle/libs.versions.toml": 'android-compile = "37"\nkotlin = "2.5.0"\nkotlinx = "9"\n',
                "gradle/android-compile-sdk.gradle": "release.minorApiLevel = 1\n",
                ".bazelrc": "# common --tool_java_runtime_version=remotejdk_11\n# build:android --@androidsdk//:api_level=36.1\n"
                            "common --java_runtime_version=remotejdk_17\ncommon --tool_java_runtime_version=remotejdk_25\n"
                            "build:android --@androidsdk//:api_level=37.2\n",
                "bazel/android_maven_lock.json": '[{"module": "kotlin-stdlib", "version": "2.5.1"}]',
            }.items():
                (root / name).parent.mkdir(parents=True, exist_ok=True)
                (root / name).write_text(text)
            self.assertEqual(benchmark.versions("gradle", root), {"jdk": "21", "sdk": "37.1", "kotlin": "2.5.0"})
            self.assertEqual(benchmark.versions("bazel", root), {"jdk": "25", "sdk": "37.2", "kotlin": "2.5.1"})
            (root / ".bazelrc").write_text("")
            with self.assertRaisesRegex(ValueError, "jdk"):
                benchmark.versions("bazel", root)

    def test_should_read_the_versions_of_this_repository(self):
        root = Path(__file__).parents[2]
        for tool in ("gradle", "bazel"):
            self.assertRegex(benchmark.versions(tool, root)["sdk"], r"^\d+\.\d+$")

    @patch.dict(os.environ, ANDROID_HOME="/sdk", ImageOS="ubuntu", ImageVersion="1", GITHUB_SHA="abc", PROFILE_MODE="",
                GITHUB_EVENT_NAME="workflow_dispatch", GITHUB_RUN_ID="42", GITHUB_RUN_ATTEMPT="1")
    def test_should_record_the_versions_that_each_build_system_reports(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for name in ("app.apk", "gradle.log", "bazel.log"):
                (root / name).write_text("")
            with patch.dict(os.environ, RUNNER_TEMP=directory), patch.multiple(
                    benchmark, DIRECTORY=root, GRADLE_APK=root / "app.apk", BAZEL_APK=root / "app.apk",
                    gradle_values=lambda log: {}, bazel_values=lambda path, log: {},
                    versions=lambda tool: {"jdk": tool, "sdk": tool, "kotlin": tool}
            ), patch.object(benchmark.subprocess, "run"), patch.object(
                    benchmark.subprocess, "check_output", return_value=BADGING):
                for tool in ("gradle", "bazel"):
                    benchmark.measure(tool, "cold")
                    inputs = json.loads((root / f"{tool}.json").read_text())["metadata"]["inputs"]
                    self.assertEqual(inputs, {
                        "image": "ubuntu-1", "jdk": tool, "sdk": tool, "kotlin": tool, "cache": "cold", "abi": "x86_64",
                        "permissions": "android.permission.QUERY_ALL_PACKAGES",
                    })

    @patch.dict(os.environ, ANDROID_HOME="/sdk")
    def test_should_reject_the_app_given_an_invalid_signature(self):
        error = benchmark.subprocess.CalledProcessError(1, "apksigner")
        with patch.object(benchmark.subprocess, "run", side_effect=error) as verify, \
                patch.object(benchmark.subprocess, "check_output", return_value=""), \
                self.assertRaises(benchmark.subprocess.CalledProcessError):
            benchmark.app_permissions(Path("app.apk"))
        verify.assert_called_once_with([Path("/sdk/build-tools/36.1.0/apksigner"), "verify", Path("app.apk")], check=True)

    def test_should_require_the_release_app_and_shell_profiling(self):
        app = """package: name='com.thomaskioko.tvmaniac' compileSdkVersion='37'
sdkVersion:'29'
targetSdkVersion:'37'
native-code: 'x86_64'
uses-permission: name='android.permission.INTERNET'
launchable-activity: name='com.thomaskioko.tvmaniac.app.MainActivity'"""
        manifest = """E: profileable (line=52)
          A: android:enabled(0x0101000e)=(type 0x12)0xffffffff
          A: android:shell(0x01010594)=(type 0x12)0xffffffff"""
        self.assertEqual(benchmark.check_app(app, manifest), "android.permission.INTERNET")
        for wrong in [app + "\napplication-debuggable", app.replace(".app.MainActivity", ".MainActivity"),
                      app.replace("x86_64", "arm64-v8a"), app.replace("sdkVersion:'29'", "sdkVersion:'23'")]:
            with self.assertRaises(ValueError):
                benchmark.check_app(wrong, manifest)
        for wrong in [manifest.replace("android:shell", "android:other"),
                      manifest.replace("0xffffffff", "0x0", 1),
                      manifest.replace("E: profileable", "E: application")]:
            with self.assertRaises(ValueError):
                benchmark.check_app(app, wrong)

    def test_should_keep_full_build_and_device_trials_separate_from_the_benchmark(self):
        for mode, scope in (("profile-apks", "bothApks"), ("profile-device", "profiles"),
                            ("benchmark-apk", "benchmarkApk")):
            with patch.dict(os.environ, PROFILE_MODE=mode):
                self.assertEqual(benchmark.scope(), scope)

    @patch.dict(os.environ, GITHUB_SHA="abc", GITHUB_RUN_ID="42", GITHUB_RUN_ATTEMPT="2")
    def test_should_reject_old_measurements_given_a_retry(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(benchmark, "DIRECTORY", Path(directory)):
            path = Path(directory) / "gradle.json"
            row = {"commit": "abc", "metadata": benchmark.identity("gradle")}
            path.write_text(json.dumps(row))
            self.assertEqual(list(benchmark.measurements()), [row])
            row["metadata"]["attempt"] = 1
            path.write_text(json.dumps(row))
            with self.assertRaises(ValueError):
                list(benchmark.measurements())

    @patch.dict(os.environ, GITHUB_REF="refs/heads/ci/trial", GITHUB_EVENT_NAME="workflow_dispatch")
    def test_should_block_metrics_writes_given_a_branch_dispatch(self):
        with self.assertRaises(ValueError):
            benchmark.record()

    @patch.dict(os.environ, GITHUB_REF="refs/heads/main", GITHUB_EVENT_NAME="workflow_dispatch",
                GITHUB_SHA="abc", GITHUB_RUN_ID="42", GITHUB_RUN_ATTEMPT="1")
    def test_should_record_both_build_tools_or_neither(self):
        with (tempfile.TemporaryDirectory() as directory, patch.object(benchmark, "DIRECTORY", Path(directory)),
              patch.object(benchmark.subprocess, "run") as append):
            row = {"commit": "abc", "metadata": benchmark.identity("gradle")}
            (Path(directory) / "gradle.json").write_text(json.dumps(row))
            with self.assertRaisesRegex(ValueError, "both"):
                benchmark.record()
            append.assert_not_called()
            for tool in ("gradle", "bazel"):
                row = {"commit": "abc", "event": "workflow_dispatch", "metadata": benchmark.identity(tool), "values": {"apkBytes": 1}}
                (Path(directory) / f"{tool}.json").write_text(json.dumps(row))
            with patch.dict(os.environ, RUNNER_TEMP=directory):
                benchmark.record()
            self.assertEqual(append.call_count, 2)


class ProfileTrialTest(unittest.TestCase):
    def test_should_detect_missing_journeys_given_fresh_reports(self):
        with tempfile.TemporaryDirectory() as directory:
            report = Path(directory) / "TEST-trial.xml"
            cases = [f'<testcase classname="app.BaselineProfileGenerator" name="{method}"/>' for method in trial.TESTS]
            report.write_text("<testsuite>" + "".join(cases) + "</testsuite>")
            trial.check_tests(Path(directory), 0)
            with self.assertRaises(ValueError):
                trial.check_tests(Path(directory), report.stat().st_mtime_ns)
            report.write_text("<testsuite>" + cases[0] + "</testsuite>")
            with self.assertRaises(ValueError):
                trial.check_tests(Path(directory), 0)

    def test_should_reject_empty_or_stale_profiles_given_a_previous_run(self):
        with tempfile.TemporaryDirectory() as directory:
            profile = Path(directory) / "baseline-prof.txt"
            profile.write_text("# no rules\n")
            with self.assertRaisesRegex(ValueError, "Empty"):
                trial.report_profile(profile, 0)
            with self.assertRaisesRegex(ValueError, "Stale"):
                trial.report_profile(profile, profile.stat().st_mtime_ns)

    def test_should_count_engine_losses_given_distinct_ktor_rules(self):
        entries = trial.rules("HSPLio/ktor/client/engine/okhttp/OkHttp;\nLio/ktor/Other;\nLio/ktor/Other;\n")
        counts = trial.package_counts(entries)
        self.assertEqual(counts["Ktor"], 2)
        self.assertEqual(counts["Ktor OkHttp engine"], 1)
        self.assertEqual(counts["OkHttp"], 0)
