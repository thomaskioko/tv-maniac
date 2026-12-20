"""Analysis tests of kmp_framework over the framework fixture."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")

visibility("//...")

FIXTURE_BUNDLE_ID = "fixture.framework"
DEBUG_LINK_OPTS = ["-Xadd-light-debug=enable"]
RELEASE_LINK_OPTS = ["-Xbinary=smallBinary=true"]

_FASTBUILD = {"//command_line_option:compilation_mode": "fastbuild"}
_OPT = {"//command_line_option:compilation_mode": "opt"}
_IOS_DEVICE = {"//command_line_option:platforms": [str(Label("//bazel/rules/tests/fixtures/framework:ios_device_platform"))]}
_IOS_SIMULATOR = {"//command_line_option:platforms": [str(Label("//bazel/rules/tests/fixtures/framework:ios_simulator_platform"))]}
_BUNDLE_ID_OPT = "-Xbinary=bundleId=" + FIXTURE_BUNDLE_ID
_STATIC_OPT = "-Xstatic-framework"

def _link_test(name, expected_opts, other_opts, config_settings):
    analysis_test(
        name = name,
        target = ":FixtureFramework_ios_simulator_arm64",
        impl = lambda env, target: _link_test_impl(env, target, expected_opts, other_opts),
        config_settings = config_settings,
    )

def _link_test_impl(env, target, expected_opts, other_opts):
    argv = env.expect.that_target(target).action_named("KotlinNativeLink").actual.argv
    env.expect.that_collection(argv).contains_at_least(expected_opts + [_BUNDLE_ID_OPT, _STATIC_OPT])
    env.expect.that_collection(argv).contains_none_of(other_opts)

def _test_debug_link_opts(name):
    _link_test(name, DEBUG_LINK_OPTS + ["-g"], RELEASE_LINK_OPTS + ["-opt"], _FASTBUILD)

def _test_release_link_opts(name):
    _link_test(name, RELEASE_LINK_OPTS + ["-opt"], DEBUG_LINK_OPTS + ["-g"], _OPT)

def _test_dynamic_link(name):
    analysis_test(
        name = name,
        target = ":FixtureDynamicFramework_ios_simulator_arm64",
        impl = lambda env, target: env.expect.that_collection(
            env.expect.that_target(target).action_named("KotlinNativeLink").actual.argv,
        ).contains_none_of([_STATIC_OPT]),
    )

def _export_test(name, target, klibs):
    analysis_test(
        name = name,
        target = target,
        impl = lambda env, target: _export_test_impl(env, target, klibs),
    )

def _export_test_impl(env, target, klibs):
    argv = env.expect.that_target(target).action_named("KotlinNativeLink").actual.argv
    exported = [arg for arg in argv if arg.startswith("-Xexport-library=")]
    for klib in klibs:
        env.expect.that_collection([arg for arg in exported if arg.endswith("/" + klib)]).has_size(1)

def _test_maven_export_simulator(name):
    _export_test(name, ":FixtureMavenFramework_ios_simulator_arm64", [
        "resources-iosSimulatorArm64Main-0.27.1.klib",
        "resources-iosSimulatorArm64Cinterop-bundleSearcherMain-0.27.1.klib",
    ])

def _test_maven_export_device(name):
    _export_test(name, ":FixtureMavenFramework_ios_arm64", [
        "resources-iosArm64Main-0.27.1.klib",
        "resources-iosArm64Cinterop-bundleSearcherMain-0.27.1.klib",
    ])

def _alias_test(name, expected_target, config_settings):
    analysis_test(
        name = name,
        target = ":FixtureFramework",
        impl = lambda env, target: env.expect.that_str(target.label.name).equals(expected_target),
        config_settings = config_settings,
    )

def _test_alias_simulator(name):
    _alias_test(name, "FixtureFramework_ios_simulator_arm64", _IOS_SIMULATOR)

def _test_alias_device(name):
    _alias_test(name, "FixtureFramework_ios_arm64", _IOS_DEVICE)

def framework_test_suite(name):
    test_suite(name = name, tests = [_test_debug_link_opts, _test_release_link_opts, _test_dynamic_link, _test_alias_simulator, _test_alias_device, _test_maven_export_simulator, _test_maven_export_device])
