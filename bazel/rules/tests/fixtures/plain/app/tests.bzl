"""Analysis tests of kmp_module over the plain fixture."""

load("@rules_kmp//kotlin:providers.bzl", "KlibInfo")
load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")
load("//bazel/rules/kmp:conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS")

_EXPECTED_OPTS = BASE_KOTLINC_OPTS + ["-opt-in=" + o for o in BASE_OPT_INS] + [
    "-opt-in=kotlin.ExperimentalStdlibApi",
    "-Xexplicit-api=strict",
]

_MAVEN_KLIB = {
    "ios_arm64": "*/kotlinx-collections-immutable-iosArm64Main-0.5.2.klib",
    "ios_simulator_arm64": "*/kotlinx-collections-immutable-iosSimulatorArm64Main-0.5.2.klib",
}

def _compile_test(name, target):
    analysis_test(name = name, target = ":app_" + target, impl = _compile_test_impl)

def _compile_test_impl(env, target):
    env.expect.that_target(target).has_provider(KlibInfo)
    action = env.expect.that_target(target).action_named("KotlinNativeCompile")
    action.argv().contains("-Xshort-module-name=app")

    # rules_kmp puts the options of kotlinc_opts last in the arguments.
    options = action.actual.argv[-len(_EXPECTED_OPTS):]
    env.expect.that_collection(options).contains_exactly(_EXPECTED_OPTS).in_order()

    # The dependency //bazel/rules/tests/fixtures/plain/base is its klib for the same target.
    t = target[KlibInfo].target
    action.argv().contains_predicate(matching.str_endswith("bazel/rules/tests/fixtures/plain/base/base_%s.header.klib" % t))
    action.argv().contains_predicate(matching.str_matches(_MAVEN_KLIB[t]))

def _test_simulator(name):
    _compile_test(name, "ios_simulator_arm64")

def _test_device(name):
    _compile_test(name, "ios_arm64")

def plain_test_suite(name):
    test_suite(name = name, tests = [_test_simulator, _test_device])
