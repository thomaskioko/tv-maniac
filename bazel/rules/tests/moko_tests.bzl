"""Analysis tests of a fixture module that generates moko-resources code through kmp_module."""

load("@rules_apple//apple:providers.bzl", "AppleResourceBundleInfo")
load("@rules_testing//lib:analysis_test.bzl", "analysis_test")
load("@rules_testing//lib:truth.bzl", "matching")

visibility("//...")

def _test_generator(name, module, settings, source_files, **_):
    bazel_package = native.package_name()
    analysis_test(
        name = name,
        target = ":%s_moko" % module,
        impl = lambda env, target: _generator_test_impl(env, target, module, settings, source_files, bazel_package),
    )

def _generator_test_impl(env, target, module, settings, source_files, bazel_package):
    outputs = ["{package}/%s_moko_%s" % (module, output) for output in ["common.srcjar", "ios.srcjar", "resources.zip"]]
    env.expect.that_target(target).default_outputs().contains_exactly(outputs)
    action = env.expect.that_target(target).action_named("Genrule")
    for source_file in source_files:
        action.inputs().contains_predicate(matching.file_path_matches("*/src/commonMain/moko-resources/" + source_file))
    command = action.actual.argv[-1].split(";")[-1].strip().split(" ")
    env.expect.that_str(command[0]).contains("codegen/moko/generator")
    env.expect.that_collection(command[1:-5]).contains_exactly([
        "--package",
        settings["package_name"],
        "--class-name",
        settings["class_name"],
        "--visibility",
        settings["visibility"],
        "--strict-line-breaks",
        settings["strict_line_breaks"],
        "--bundle-id",
        settings["bundle_id"],
        "--base-localization-region",
        settings["base_localization_region"],
        "--resource-keys",
        settings["resource_keys"],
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

def _test_simulator(name, module, **_):
    _klib_test(name, "ios_simulator_arm64", module)

def _test_device(name, module, **_):
    _klib_test(name, "ios_arm64", module)

def _test_bundle(name, module, **_):
    analysis_test(
        name = name,
        target = ":%s_moko_bundle" % module,
        impl = lambda env, target: env.expect.that_target(target).has_provider(AppleResourceBundleInfo),
    )

def _test_lproj(name, module, lproj_files, **_):
    bazel_package = native.package_name()
    analysis_test(
        name = name,
        target = ":%s_moko_lproj" % module,
        impl = lambda env, target: env.expect.that_target(target).default_outputs().contains_exactly(
            ["%s/%s_moko_lproj/%s" % (bazel_package, module, lproj_file) for lproj_file in lproj_files],
        ),
    )

def _test_plist(name, module, settings, **_):
    analysis_test(
        name = name,
        target = ":%s_moko_bundle_plist" % module,
        impl = lambda env, target: _plist_test_impl(env, target, settings),
    )

def _plist_test_impl(env, target, settings):
    content = env.expect.that_target(target).action_named("FileWrite").content()
    content.contains("<key>CFBundleDevelopmentRegion</key>\n    <string>%s</string>" % settings["base_localization_region"])
    content.contains("<key>CFBundleIdentifier</key>\n    <string>%s</string>" % settings["bundle_id"])

def moko_test_suite(name, module, settings, source_files, lproj_files):
    """The analysis tests of the generator action of `module`, of the klib action of each target, and of the bundle.

    Args:
      name: The name of the test suite.
      module: The name of the kmp_module in this package.
      settings: Every setting that the generator gets, by key, as the macro must resolve them from the moko attribute.
      source_files: The paths of the resource files below src/commonMain/moko-resources that the generator must get.
      lproj_files: The files of the resource bundle that the macro must name, such as en.lproj/Localizable.strings.
    """
    tests = []
    for kind, test in {
        "generator": _test_generator,
        "simulator": _test_simulator,
        "device": _test_device,
        "bundle": _test_bundle,
        "lproj": _test_lproj,
        "plist": _test_plist,
    }.items():
        test_name = "%s_test_%s" % (module, kind)
        test(
            name = test_name,
            module = module,
            settings = settings,
            source_files = source_files,
            lproj_files = lproj_files,
        )
        tests.append(":" + test_name)
    native.test_suite(name = name, tests = tests)
