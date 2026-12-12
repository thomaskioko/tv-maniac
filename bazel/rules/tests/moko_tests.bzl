"""Analysis tests of a fixture module that generates moko-resources code through kmp_module."""

load("@rules_apple//apple:providers.bzl", "AppleResourceBundleInfo")
load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")

visibility("//...")

def _test_generator(name, module, kotlin_package, source_files):
    bazel_package = native.package_name()
    analysis_test(
        name = name,
        target = ":%s_moko" % module,
        impl = lambda env, target: _generator_test_impl(env, target, module, kotlin_package, source_files, bazel_package),
    )

def _generator_test_impl(env, target, module, kotlin_package, source_files, bazel_package):
    outputs = ["{package}/%s_moko_%s" % (module, output) for output in ["common.srcjar", "ios.srcjar", "resources.zip"]]
    env.expect.that_target(target).default_outputs().contains_exactly(outputs)
    action = env.expect.that_target(target).action_named("Genrule")
    for source_file in source_files:
        action.inputs().contains_predicate(matching.file_path_matches("*/src/commonMain/moko-resources/" + source_file))
    command = action.actual.argv[-1].split(";")[-1].strip().split(" ")
    env.expect.that_str(command[0]).contains("codegen/moko/generator")
    env.expect.that_collection(command[1:-5]).contains_exactly([
        "--package",
        kotlin_package,
        "--class-name",
        "MR",
        "--visibility",
        "Public",
        "--strict-line-breaks",
        "false",
        "--bundle-id",
        kotlin_package + ".main",
        "--base-localization-region",
        "en",
        "--resource-keys",
        "false",
        "--resources-dir",
        bazel_package + "/src/commonMain/moko-resources",
        "--common-srcjar",
    ]).in_order()
    for flag, output in zip(["--common-srcjar", "--ios-srcjar", "--resources-zip"], outputs):
        env.expect.that_str(command[command.index(flag) + 1]).contains(output.replace("{package}/", ""))

def _klib_test(name, expected_target, module):
    analysis_test(
        name = name,
        target = ":%s_%s" % (module, expected_target),
        impl = lambda env, target: _klib_test_impl(env, target, module),
    )

def _klib_test_impl(env, klib, module):
    argv = env.expect.that_target(klib).action_named("KotlinNativeCompile").actual.argv
    moko_args = env.expect.that_collection([arg for arg in argv if "%s_moko_" % module in arg])
    moko_args.has_size(2)
    moko_args.contains_predicate(matching.str_matches("commonMain=*%s_moko_common.srcjar" % module))
    moko_args.contains_predicate(matching.str_matches("iosMain=*%s_moko_ios.srcjar" % module))

def _test_simulator(name, module, **generator_args):
    _klib_test(name, "ios_simulator_arm64", module)

def _test_device(name, module, **generator_args):
    _klib_test(name, "ios_arm64", module)

def _test_bundle(name, module, **generator_args):
    analysis_test(
        name = name,
        target = ":%s_moko_bundle" % module,
        impl = lambda env, target: env.expect.that_target(target).has_provider(AppleResourceBundleInfo),
    )

def moko_test_suite(name, module, kotlin_package, source_files):
    """The analysis tests of the generator action of `module`, of the klib action of each target, and of the bundle.

    Args:
      name: The name of the test suite.
      module: The name of the kmp_module in this package.
      kotlin_package: The package_name of the moko setting of the module.
      source_files: The paths of the resource files below src/commonMain/moko-resources that the generator must get.
    """
    test_suite(
        name = name,
        tests = [_test_generator, _test_simulator, _test_device, _test_bundle],
        test_kwargs = {
            "module": module,
            "kotlin_package": kotlin_package,
            "source_files": source_files,
        },
    )
