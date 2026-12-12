"""Analysis tests of kmp_module over the sqldelight fixture."""

load("@rules_kmp//kotlin:providers.bzl", "KlibInfo")
load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")

def _test_compile(name):
    analysis_test(name = name, target = ":sqldelight_ios_simulator_arm64", impl = _test_compile_impl)

def _test_compile_impl(env, target):
    env.expect.that_target(target).has_provider(KlibInfo)
    action = env.expect.that_target(target).action_named("KotlinNativeCompile")
    action.argv().contains("-Xshort-module-name=sqldelight")
    action.argv().contains_predicate(matching.str_matches("-Xplugin=*metro_compiler*"))
    action.inputs().contains_predicate(matching.file_basename_equals("sqldelight_FixtureDatabase.srcjar"))

def sqldelight_test_suite(name):
    test_suite(name = name, tests = [_test_compile])
