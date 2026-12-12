"""Analysis tests of kmp_module over the ksp fixtures: app (both runs), common_only and native_only."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")
load("//bazel/rules/kmp:conventions.bzl", "LANGUAGE_VERSION")

visibility("//...")

_SRC = "bazel/rules/tests/fixtures/ksp/%s/src/%s/kotlin/fixture/ksp/%s"
_COMMON_JAR = "fixtures/ksp/processor/processor.jar"
_NATIVE_JAR = "fixtures/ksp/native_processor/native_processor.jar"

def _processor_jars(argv):
    return [argv[index + 1] for index, arg in enumerate(argv) if arg == "--processor_cp" and argv[index + 1].endswith("processor.jar")]

def _ksp_run(env, run_target, module, expected_target, main_class, processor_jar):
    action = env.expect.that_target(run_target).action_named("KotlinKsp")
    action.argv().contains(main_class)
    action.argv().contains("-module-name=tv-maniac.fixtures.ksp:" + module)
    action.argv().contains("-language-version=" + LANGUAGE_VERSION)
    action.argv().contains("-api-version=" + LANGUAGE_VERSION)
    action.argv().contains_predicate(matching.str_matches("-libraries=*/annotations_%s.klib*" % expected_target))
    action.argv().contains_predicate(matching.str_matches("-libraries=*klib/platform/%s/*" % expected_target))
    processor_jars = _processor_jars(action.actual.argv)
    env.expect.that_collection(processor_jars).has_size(1)
    env.expect.that_str(processor_jars[0]).contains(processor_jar)
    return action

def _expect_srcjar(env, run_target, module, mode, expected_target):
    env.expect.that_target(run_target).default_outputs().contains_exactly(["{package}/%s_ksp_%s_%s.srcjar" % (module, mode, expected_target)])

def _args_containing(argv, text):
    return [arg for arg in argv if text in arg]

def _app_test(name, expected_target):
    analysis_test(
        name = name,
        targets = {
            "klib": ":app_" + expected_target,
            "ksp_common": ":app_ksp_common_" + expected_target,
            "ksp_native": ":app_ksp_native_" + expected_target,
        },
        impl = lambda env, targets: _app_test_impl(env, targets, expected_target),
    )

def _app_test_impl(env, targets, expected_target):
    _expect_srcjar(env, targets.ksp_common, "app", "common", expected_target)
    common_run = _ksp_run(env, targets.ksp_common, "app", expected_target, "com.google.devtools.ksp.cmdline.KSPCommonMain", _COMMON_JAR)
    common_run.argv().contains("common=" + _SRC % ("app", "commonMain", "Alpha.kt"))

    _expect_srcjar(env, targets.ksp_native, "app", "native", expected_target)
    native_run = _ksp_run(env, targets.ksp_native, "app", expected_target, "com.google.devtools.ksp.cmdline.KSPNativeMain", _NATIVE_JAR)
    native_run.argv().contains("-target=" + expected_target)
    native_run.argv().contains("main=" + _SRC % ("app", "nativeMain", "Gamma.kt"))
    native_run.argv().contains("main=" + _SRC % ("app", "appleMain", "Delta.kt"))
    native_run.argv().contains("main=" + _SRC % ("app", "iosMain", "Beta.kt"))
    native_run.argv().contains("common=" + _SRC % ("app", "commonMain", "Alpha.kt"))
    native_run.argv().contains_predicate(matching.str_matches("main=*/fixtures/ksp/app/app_ksp_common_%s.srcjar" % expected_target))

    klib_action = env.expect.that_target(targets.klib).action_named("KotlinNativeCompile")
    klib_action.argv().contains_predicate(matching.str_matches("commonMain=*/fixtures/ksp/app/app_ksp_common_%s.srcjar" % expected_target))
    klib_action.argv().contains_predicate(matching.str_matches("iosMain=*/fixtures/ksp/app/app_ksp_native_%s.srcjar" % expected_target))

def _common_only_test(name, expected_target):
    analysis_test(
        name = name,
        targets = {
            "klib": ":common_only_" + expected_target,
            "ksp_common": ":common_only_ksp_common_" + expected_target,
        },
        impl = lambda env, targets: _common_only_test_impl(env, targets, expected_target),
    )

def _common_only_test_impl(env, targets, expected_target):
    _expect_srcjar(env, targets.ksp_common, "common_only", "common", expected_target)
    common_run = _ksp_run(env, targets.ksp_common, "common_only", expected_target, "com.google.devtools.ksp.cmdline.KSPCommonMain", _COMMON_JAR)
    common_run.argv().contains("common=" + _SRC % ("common_only", "commonMain", "Zeta.kt"))

    argv = env.expect.that_target(targets.klib).action_named("KotlinNativeCompile").actual.argv
    env.expect.that_collection(_args_containing(argv, "common_only_ksp_common_%s.srcjar" % expected_target)).has_size(1)
    env.expect.that_collection(_args_containing(argv, "ksp_native")).has_size(0)

def _native_only_test(name, expected_target):
    analysis_test(
        name = name,
        targets = {
            "klib": ":native_only_" + expected_target,
            "ksp_native": ":native_only_ksp_native_" + expected_target,
        },
        impl = lambda env, targets: _native_only_test_impl(env, targets, expected_target),
    )

def _native_only_test_impl(env, targets, expected_target):
    _expect_srcjar(env, targets.ksp_native, "native_only", "native", expected_target)
    native_run = _ksp_run(env, targets.ksp_native, "native_only", expected_target, "com.google.devtools.ksp.cmdline.KSPNativeMain", _NATIVE_JAR)
    native_run.argv().contains("-target=" + expected_target)
    native_run.argv().contains("main=" + _SRC % ("native_only", "iosMain", "Eta.kt"))
    native_run.argv().contains("common=" + _SRC % ("native_only", "commonMain", "Plain.kt"))
    env.expect.that_collection(_args_containing(native_run.actual.argv, "ksp_common")).has_size(0)

    argv = env.expect.that_target(targets.klib).action_named("KotlinNativeCompile").actual.argv
    env.expect.that_collection(_args_containing(argv, "native_only_ksp_native_%s.srcjar" % expected_target)).has_size(1)
    env.expect.that_collection(_args_containing(argv, "ksp_common")).has_size(0)

def _test_app_simulator(name):
    _app_test(name, "ios_simulator_arm64")

def _test_app_device(name):
    _app_test(name, "ios_arm64")

def _test_common_only_simulator(name):
    _common_only_test(name, "ios_simulator_arm64")

def _test_common_only_device(name):
    _common_only_test(name, "ios_arm64")

def _test_native_only_simulator(name):
    _native_only_test(name, "ios_simulator_arm64")

def _test_native_only_device(name):
    _native_only_test(name, "ios_arm64")

def ksp_test_suite(name):
    test_suite(name = name, tests = [_test_app_simulator, _test_app_device])

def common_only_test_suite(name):
    test_suite(name = name, tests = [_test_common_only_simulator, _test_common_only_device])

def native_only_test_suite(name):
    test_suite(name = name, tests = [_test_native_only_simulator, _test_native_only_device])
