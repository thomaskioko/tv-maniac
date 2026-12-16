"""Unit tests of the functions that kmp_module is built from."""

load("@bazel_skylib//lib:unittest.bzl", "asserts", "unittest")
load("//bazel/rules/kmp:conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "LANGUAGE_VERSION", "REFINES", "TARGETS")
load("//bazel/rules/codegen/sqldelight:dialects.bzl", "SQLDELIGHT_DIALECTS")
load("//bazel/rules/kmp:kmp_module.bzl", "group_srcs", "klib_dep", "klib_name", "ksp_name", "merge_kotlinc_opts", "sqldelight_databases_error", "sqldelight_dialect_error")

visibility("//...")

def _dep_label_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, Label("//a/b:b_ios_arm64"), klib_dep(Label("//a/b"), "ios_arm64"))
    asserts.equals(env, Label("//a/b:b_ios_simulator_arm64"), klib_dep(Label("//a/b"), "ios_simulator_arm64"))
    asserts.equals(env, Label("//core/logger/api:api_ios_arm64"), klib_dep(Label("//core/logger/api"), "ios_arm64"))
    return unittest.end(env)

_dep_label_test = unittest.make(_dep_label_impl)

def _klib_name_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, ["data_ios_simulator_arm64", "data_ios_arm64"], [klib_name("data", target) for target in TARGETS])
    return unittest.end(env)

_klib_name_test = unittest.make(_klib_name_impl)

def _ksp_name_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, ["data_ksp_common_ios_simulator_arm64", "data_ksp_common_ios_arm64"], [ksp_name("data", "common", target) for target in TARGETS])
    asserts.equals(env, ["data_ksp_native_ios_simulator_arm64", "data_ksp_native_ios_arm64"], [ksp_name("data", "native", target) for target in TARGETS])
    return unittest.end(env)

_ksp_name_test = unittest.make(_ksp_name_impl)

def _merge_order_impl(ctx):
    env = unittest.begin(ctx)
    expected = BASE_KOTLINC_OPTS + ["-opt-in=" + opt_in for opt_in in BASE_OPT_INS] + ["-opt-in=my.Own", "-Xown"]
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

def _merge_operands_impl(ctx):
    env = unittest.begin(ctx)
    base = merge_kotlinc_opts([], [])
    asserts.equals(env, base + ["-api-version", "2.5"], merge_kotlinc_opts([], ["-api-version", "2.5"]))
    asserts.equals(env, base + ["-api-version", "2.5"], merge_kotlinc_opts([], ["-language-version", "2.5", "-api-version", "2.5"]))
    asserts.equals(env, base + ["-language-version", "2.4"], merge_kotlinc_opts([], ["-language-version", "2.4"]))
    return unittest.end(env)

_merge_operands_test = unittest.make(_merge_operands_impl)

def _group_srcs_impl(ctx):
    env = unittest.begin(ctx)
    grouped = group_srcs({
        "ios/Actual.kt": "iosMain",
        "common/B.kt": "commonMain",
        "other/Odd.kt": "jvmMain",
        "common/A.kt": "commonMain",
    })
    asserts.equals(env, ["commonMain", "iosMain"], grouped.groups.keys())
    asserts.equals(env, ["common/B.kt", "common/A.kt"], grouped.groups["commonMain"])
    asserts.equals(env, ["ios/Actual.kt"], grouped.groups["iosMain"])
    asserts.equals(env, [("other/Odd.kt", "jvmMain")], grouped.unknown)
    asserts.equals(env, [], group_srcs({}).unknown)
    return unittest.end(env)

_group_srcs_test = unittest.make(_group_srcs_impl)

def _sqldelight_databases_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, None, sqldelight_databases_error({}))
    asserts.equals(env, None, sqldelight_databases_error({"AppDatabase": "app.db"}))
    error = sqldelight_databases_error({"AppDatabase": "app.db", "CacheDatabase": "cache.db"})
    asserts.true(env, "AppDatabase" in error and "CacheDatabase" in error, "the error names the databases: %s" % error)
    return unittest.end(env)

_sqldelight_databases_test = unittest.make(_sqldelight_databases_impl)

def _sqldelight_dialect_impl(ctx):
    env = unittest.begin(ctx)
    for dialect in SQLDELIGHT_DIALECTS:
        asserts.equals(env, None, sqldelight_dialect_error(dialect))
    asserts.true(env, "sqlite_3_25" in SQLDELIGHT_DIALECTS, "the default dialect is supported")
    error = sqldelight_dialect_error("postgresql")
    asserts.true(env, "postgresql" in error and SQLDELIGHT_DIALECTS[0] in error, "the error names the dialect and the supported ones: %s" % error)
    return unittest.end(env)

_sqldelight_dialect_test = unittest.make(_sqldelight_dialect_impl)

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
        _ksp_name_test,
        _merge_order_test,
        _merge_no_repeats_test,
        _merge_operands_test,
        _group_srcs_test,
        _sqldelight_databases_test,
        _sqldelight_dialect_test,
        _conventions_test,
    )
