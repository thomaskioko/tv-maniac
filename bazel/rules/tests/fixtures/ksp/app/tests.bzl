"""Analysis tests of kmp_module over the ksp fixture."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")

_SRC = "bazel/rules/tests/fixtures/ksp/app/src/%s/kotlin/fixture/ksp/%s"

def _ksp_test(name, expected_target):
    analysis_test(
        name = name,
        targets = {
            "klib": ":app_" + expected_target,
            "ksp_common": ":app_ksp_common_" + expected_target,
            "ksp_native": ":app_ksp_native_" + expected_target,
        },
        impl = lambda env, targets: _ksp_test_impl(env, targets, expected_target),
    )

def _ksp_test_impl(env, targets, expected_target):
    common = env.expect.that_target(targets.ksp_common)
    common.default_outputs().contains_exactly(["{package}/app_ksp_common_%s.srcjar" % expected_target])
    common_action = common.action_named("KotlinKsp")
    common_action.argv().contains("com.google.devtools.ksp.cmdline.KSPCommonMain")
    common_action.argv().contains("common=" + _SRC % ("commonMain", "Alpha.kt"))
    common_action.argv().contains_predicate(matching.str_endswith("fixtures/ksp/processor/processor.jar"))

    native = env.expect.that_target(targets.ksp_native)
    native.default_outputs().contains_exactly(["{package}/app_ksp_native_%s.srcjar" % expected_target])
    native_action = native.action_named("KotlinKsp")
    native_action.argv().contains("com.google.devtools.ksp.cmdline.KSPNativeMain")
    native_action.argv().contains("-target=" + expected_target)
    native_action.argv().contains("main=" + _SRC % ("iosMain", "Beta.kt"))
    native_action.argv().contains("common=" + _SRC % ("commonMain", "Alpha.kt"))
    native_action.argv().contains_predicate(matching.str_endswith("app_ksp_common_%s.srcjar" % expected_target))

    klib_action = env.expect.that_target(targets.klib).action_named("KotlinNativeCompile")
    klib_action.argv().contains_predicate(matching.str_matches("commonMain=*/fixtures/ksp/app/app_ksp_common_%s.srcjar" % expected_target))
    klib_action.argv().contains_predicate(matching.str_matches("iosMain=*/fixtures/ksp/app/app_ksp_native_%s.srcjar" % expected_target))

def _test_simulator(name):
    _ksp_test(name, "ios_simulator_arm64")

def _test_device(name):
    _ksp_test(name, "ios_arm64")

def ksp_test_suite(name):
    test_suite(name = name, tests = [_test_simulator, _test_device])
