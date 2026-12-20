"""Analysis tests of kmp_module over the plain fixture."""

load("@rules_kmp//kotlin:providers.bzl", "KlibInfo")
load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")
load("//bazel/rules/kmp:conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS")

visibility("//...")

_EXPECTED_OPTS = BASE_KOTLINC_OPTS + ["-opt-in=" + opt_in for opt_in in BASE_OPT_INS] + [
    "-opt-in=kotlin.ExperimentalStdlibApi",
    "-Xrender-internal-diagnostic-names",
]

_MAVEN_KLIB = {
    "ios_arm64": "*/kotlinx-collections-immutable-iosArm64Main-0.5.2.klib",
    "ios_simulator_arm64": "*/kotlinx-collections-immutable-iosSimulatorArm64Main-0.5.2.klib",
}

_SRC = "bazel/rules/tests/fixtures/plain/app/src/%s/kotlin/fixture/app/%s"

def _compile_test(name, expected_target):
    analysis_test(
        name = name,
        target = ":app_" + expected_target,
        impl = lambda env, target: _compile_test_impl(env, target, expected_target),
    )

def _compile_test_impl(env, target, expected_target):
    env.expect.that_target(target).has_provider(KlibInfo)
    env.expect.that_str(target[KlibInfo].target).equals(expected_target)
    action = env.expect.that_target(target).action_named("KotlinNativeCompile")
    argv = action.actual.argv
    action.argv().contains("-Xshort-module-name=app")
    env.expect.that_str(argv[argv.index("-module-name") + 1]).equals("tv-maniac.fixtures.plain:app")

    env.expect.that_collection([arg for arg in argv if arg.startswith("-Xplugin=")]).has_size(0)

    # rules_kmp puts the options of kotlinc_opts last in the arguments.
    options = argv[-len(_EXPECTED_OPTS):]
    env.expect.that_collection(options).contains_exactly(_EXPECTED_OPTS).in_order()

    action.argv().contains("commonMain=" + _SRC % ("commonMain", "Greetings.kt"))
    action.argv().contains("commonMain=" + _SRC % ("commonMain", "Platform.kt"))
    action.argv().contains("iosMain=" + _SRC % ("iosMain", "Platform.ios.kt"))

    action.argv().contains_predicate(matching.str_endswith("bazel/rules/tests/fixtures/plain/base/base_%s.header.klib" % expected_target))
    action.argv().contains_predicate(matching.str_matches(_MAVEN_KLIB[expected_target]))

def _test_simulator(name):
    _compile_test(name, "ios_simulator_arm64")

def _test_device(name):
    _compile_test(name, "ios_arm64")

def plain_test_suite(name):
    test_suite(name = name, tests = [_test_simulator, _test_device])
