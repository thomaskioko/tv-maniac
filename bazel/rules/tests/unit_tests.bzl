"""Unit tests of the functions that kmp_module is built from."""

load("@bazel_skylib//lib:unittest.bzl", "asserts", "unittest")
load("//bazel/rules/kmp:conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "LANGUAGE_VERSION", "REFINES", "TARGETS")
load("//bazel/rules/codegen:build_config.bzl", "build_config_source", "kotlin_string")
load("//bazel/rules/codegen/moko:settings.bzl", "MOKO_DEFAULTS", "MOKO_RESOURCES_FOLDER", "MOKO_SETTING_KEYS")
load("//bazel/rules/codegen/sqldelight:dialects.bzl", "SQLDELIGHT_DIALECTS")
load("//bazel/rules/kmp:kmp_module.bzl", "group_srcs", "klib_dep", "klib_name", "ksp_name", "merge_kotlinc_opts", "moko_error", "moko_info_plist", "moko_lproj_files", "moko_settings", "sqldelight_databases_error", "sqldelight_dialect_error")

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

def _moko_src(path, package = "i18n/generator"):
    return Label("//%s:%s/%s" % (package, MOKO_RESOURCES_FOLDER, path))

def _moko_settings_impl(ctx):
    env = unittest.begin(ctx)
    settings = moko_settings({"package_name": "com.example.i18n"})
    asserts.equals(env, "com.example.i18n.main", settings["bundle_id"])
    for key, default in MOKO_DEFAULTS.items():
        asserts.equals(env, default, settings[key])
    asserts.equals(env, sorted(MOKO_SETTING_KEYS), sorted(settings.keys()))
    own = moko_settings({"package_name": "com.example.i18n", "bundle_id": "com.example.bundle", "class_name": "Strings", "base_localization_region": "de"})
    asserts.equals(env, ["com.example.bundle", "Strings", "de"], [own["bundle_id"], own["class_name"], own["base_localization_region"]])
    return unittest.end(env)

_moko_settings_test = unittest.make(_moko_settings_impl)

def _moko_error_impl(ctx):
    env = unittest.begin(ctx)
    package = "i18n/generator"
    srcs = [_moko_src("base/strings.xml"), _moko_src("de/plurals.xml")]
    asserts.equals(env, None, moko_error({}, [], package))
    asserts.equals(env, None, moko_error({"package_name": "com.example.i18n"}, srcs, package))
    asserts.equals(env, None, moko_error({"package_name": "com.example.i18n", "visibility": "Internal", "resource_keys": "true"}, srcs, package))
    asserts.true(env, "moko_srcs needs moko" in moko_error({}, srcs, package))
    asserts.true(env, "package_name" in moko_error({"class_name": "MR"}, srcs, package))
    asserts.true(env, "packageName" in moko_error({"package_name": "a.b", "packageName": "a.b"}, srcs, package))
    asserts.true(env, "Private" in moko_error({"package_name": "a.b", "visibility": "Private"}, srcs, package))
    asserts.true(env, "resource_keys" in moko_error({"package_name": "a.b", "resource_keys": "yes"}, srcs, package))
    asserts.true(env, "moko_srcs" in moko_error({"package_name": "a.b"}, [], package))
    asserts.true(env, "class_name" in moko_error({"package_name": "a.b", "class_name": "Strings", "resource_keys": "true"}, srcs, package))
    asserts.equals(env, None, moko_error({"package_name": "a.b", "class_name": "Strings"}, srcs, package))
    asserts.equals(env, None, moko_error({"package_name": "a.b", "class_name": "MR", "resource_keys": "true"}, srcs, package))
    return unittest.end(env)

_moko_error_test = unittest.make(_moko_error_impl)

def _moko_srcs_error_impl(ctx):
    env = unittest.begin(ctx)
    package = "i18n/generator"
    moko = {"package_name": "a.b"}
    for path in ["base/images/logo.png", "base/colors.xml", "strings.xml", "base/de/strings.xml", "base/strings.json"]:
        error = moko_error(moko, [_moko_src(path)], package)
        asserts.true(env, path in error, "the error names %s: %s" % (path, error))
    asserts.equals(env, None, moko_error(moko, [_moko_src("fr/strings_extra.xml")], package))
    other_package = moko_error(moko, [_moko_src("base/strings.xml", "other")], package)
    asserts.true(env, "other" in other_package, "a file of another package is an error: %s" % other_package)
    outside_folder = moko_error(moko, [Label("//i18n/generator:src/commonMain/sqldelight/base/strings.xml")], package)
    asserts.true(env, "sqldelight" in outside_folder, "a file outside the moko-resources folder is an error: %s" % outside_folder)
    return unittest.end(env)

_moko_srcs_error_test = unittest.make(_moko_srcs_error_impl)

def _moko_lproj_files_impl(ctx):
    env = unittest.begin(ctx)
    srcs = [
        _moko_src("fr/plurals.xml"),
        _moko_src("base/strings.xml"),
        _moko_src("fr/strings.xml"),
        _moko_src("base/plurals.xml"),
        _moko_src("fr/strings_extra.xml"),
    ]
    asserts.equals(env, [
        "en.lproj/Localizable.strings",
        "en.lproj/Localizable.stringsdict",
        "fr.lproj/Localizable.strings",
        "fr.lproj/Localizable.stringsdict",
    ], moko_lproj_files(srcs, "en"))
    asserts.equals(env, ["de.lproj/Localizable.strings"], moko_lproj_files([_moko_src("base/strings.xml")], "de"))
    asserts.equals(env, ["pt-BR.lproj/Localizable.strings"], moko_lproj_files([_moko_src("pt-rBR/strings.xml")], "en"))
    return unittest.end(env)

_moko_lproj_files_test = unittest.make(_moko_lproj_files_impl)

def _moko_info_plist_impl(ctx):
    env = unittest.begin(ctx)
    plist = moko_info_plist("com.example.i18n.main", "en")
    asserts.equals(env, ["    <string>en</string>", "    <string>com.example.i18n.main</string>"], [line for line in plist if line.startswith("    <string>")])
    asserts.equals(env, ["<plist version=\"1.0\">", "</plist>"], [plist[2], plist[-1]])
    return unittest.end(env)

_moko_info_plist_test = unittest.make(_moko_info_plist_impl)

def _kotlin_string_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, '"plain"', kotlin_string("plain"))
    asserts.equals(env, '"a\\"b"', kotlin_string('a"b'))
    asserts.equals(env, '"a\\\\b"', kotlin_string("a\\b"))
    asserts.equals(env, '"\\$value"', kotlin_string("$value"))
    asserts.equals(env, '"a\\nb"', kotlin_string("a\nb"))
    return unittest.end(env)

_kotlin_string_test = unittest.make(_kotlin_string_impl)

def _build_config_source_impl(ctx):
    env = unittest.begin(ctx)
    source = build_config_source("fixture.buildconfig", {"GREETING": "hello"}, {"TOKEN": "from-the-environment"}, {"IS_DEBUG": "true", "IS_OFF": "no"}, {"RETRIES": "3"})
    asserts.equals(env, "\n".join([
        "package fixture.buildconfig",
        "",
        "public object BuildConfig {",
        '    public const val GREETING: String = "hello"',
        "",
        '    public const val TOKEN: String = "from-the-environment"',
        "",
        "    public const val IS_DEBUG: Boolean = true",
        "",
        "    public const val IS_OFF: Boolean = false",
        "",
        "    public const val RETRIES: Int = 3",
        "}",
        "",
    ]), source)
    asserts.true(env, 'TOKEN: String = ""' in build_config_source("a.b", {}, {"TOKEN": ""}, {}, {}), "a missing secret is an empty string")
    return unittest.end(env)

_build_config_source_test = unittest.make(_build_config_source_impl)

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
        _moko_settings_test,
        _moko_error_test,
        _moko_srcs_error_test,
        _moko_lproj_files_test,
        _moko_info_plist_test,
        _kotlin_string_test,
        _build_config_source_test,
        _conventions_test,
    )
