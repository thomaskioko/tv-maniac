"""Unit tests of the functions that kmp_module is built from."""

load("@bazel_skylib//lib:unittest.bzl", "asserts", "unittest")
load("//bazel/rules/kmp:conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "LANGUAGE_VERSION", "REFINES", "TARGETS")
load("//bazel/rules/kmp:kmp_module.bzl", "klib_dep", "klib_name", "merge_kotlinc_opts")

def _dep_label_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, Label("//a/b:b_ios_arm64"), klib_dep(Label("//a/b"), "ios_arm64"))
    asserts.equals(env, Label("//a/b:b_ios_simulator_arm64"), klib_dep(Label("//a/b"), "ios_simulator_arm64"))
    asserts.equals(env, Label("//core/logger/api:api_ios_arm64"), klib_dep(Label("//core/logger/api"), "ios_arm64"))
    return unittest.end(env)

_dep_label_test = unittest.make(_dep_label_impl)

def _klib_name_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, ["data_ios_simulator_arm64", "data_ios_arm64"], [klib_name("data", t) for t in TARGETS])
    return unittest.end(env)

_klib_name_test = unittest.make(_klib_name_impl)

def _merge_order_impl(ctx):
    env = unittest.begin(ctx)
    expected = BASE_KOTLINC_OPTS + ["-opt-in=" + o for o in BASE_OPT_INS] + ["-opt-in=my.Own", "-Xown"]
    asserts.equals(env, expected, merge_kotlinc_opts(["my.Own"], ["-Xown"]))
    return unittest.end(env)

_merge_order_test = unittest.make(_merge_order_impl)

def _merge_no_repeats_impl(ctx):
    env = unittest.begin(ctx)
    repeats = merge_kotlinc_opts([BASE_OPT_INS[0], "my.Own", "my.Own"], [BASE_KOTLINC_OPTS[0], "-Xown", "-Xown"])
    asserts.equals(env, len(repeats), len(depset(repeats).to_list()))
    asserts.equals(env, merge_kotlinc_opts([], []) + ["-opt-in=my.Own", "-Xown"], repeats)
    return unittest.end(env)

_merge_no_repeats_test = unittest.make(_merge_no_repeats_impl)

def _conventions_impl(ctx):
    env = unittest.begin(ctx)
    index = BASE_KOTLINC_OPTS.index("-language-version")
    asserts.equals(env, LANGUAGE_VERSION, BASE_KOTLINC_OPTS[index + 1])
    for refine in REFINES:
        for fragment in refine.split(":"):
            asserts.true(env, fragment in FRAGMENTS, "%s of %s is not a fragment" % (fragment, refine))
    return unittest.end(env)

_conventions_test = unittest.make(_conventions_impl)

def kmp_module_unit_tests(name):
    unittest.suite(
        name,
        _dep_label_test,
        _klib_name_test,
        _merge_order_test,
        _merge_no_repeats_test,
        _conventions_test,
    )
