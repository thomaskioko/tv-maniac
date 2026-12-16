"""Analysis tests of a fixture module that compiles a BuildConfig.kt through kmp_module."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test")
load("@rules_testing//lib:truth.bzl", "matching")

visibility("//...")

def _klib_test(name, expected_target, module, source_file):
    analysis_test(
        name = name,
        target = ":%s_%s" % (module, expected_target),
        impl = lambda env, target: _klib_test_impl(env, target, source_file),
    )

def _klib_test_impl(env, klib, source_file):
    action = env.expect.that_target(klib).action_named("KotlinNativeCompile")
    source_args = env.expect.that_collection([arg for arg in action.actual.argv if arg.endswith("/" + source_file)])
    source_args.has_size(1)
    source_args.contains_predicate(matching.str_matches("commonMain=*"))
    env.expect.that_target(klib).tags().contains("no-cache")

def _ksp_test(name, expected_target, module, mode, source_file):
    analysis_test(
        name = name,
        target = ":%s_ksp_%s_%s" % (module, mode, expected_target),
        impl = lambda env, target: _ksp_test_impl(env, target, source_file),
    )

def _ksp_test_impl(env, ksp, source_file):
    action = env.expect.that_target(ksp).action_named("KotlinKsp")
    source_args = env.expect.that_collection([arg for arg in action.actual.argv if arg.endswith("/" + source_file)])
    source_args.has_size(1)
    source_args.contains_predicate(matching.str_matches("common=*"))
    env.expect.that_target(ksp).tags().contains("no-cache")

def _test_simulator(name, module, source_file):
    _klib_test(name, "ios_simulator_arm64", module, source_file)

def _test_device(name, module, source_file):
    _klib_test(name, "ios_arm64", module, source_file)

def build_config_test_suite(name, module, source_file):
    """The analysis tests of the klib of each target of `module`: it compiles `source_file` as a commonMain source, and carries the no-cache tag.

    Args:
      name: The name of the test suite.
      module: The name of the kmp_module in this package.
      source_file: The file name of the BuildConfig source, such as BuildConfig.kt.
    """
    tests = []
    for kind, test in {"simulator": _test_simulator, "device": _test_device}.items():
        test_name = "%s_test_%s" % (module, kind)
        test(name = test_name, module = module, source_file = source_file)
        tests.append(":" + test_name)
    native.test_suite(name = name, tests = tests)

def build_config_ksp_test_suite(name, module, source_file):
    """The analysis tests of the KSP actions of `module`: each takes `source_file` as a common source, and carries the no-cache tag.

    Args:
      name: The name of the test suite.
      module: The name of the kmp_module in this package, with ksp and ksp_native.
      source_file: The file name of the BuildConfig source, such as BuildConfig.kt.
    """
    tests = []
    for target in ["ios_simulator_arm64", "ios_arm64"]:
        for mode in ["common", "native"]:
            test_name = "%s_ksp_test_%s_%s" % (module, mode, target)
            _ksp_test(test_name, target, module, mode, source_file)
            tests.append(":" + test_name)
    native.test_suite(name = name, tests = tests)
