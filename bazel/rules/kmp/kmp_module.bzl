"""kmp_module: the Bazel side of the app.kmp convention plugin of app-gradle-plugins."""

load("@rules_kmp//kotlin:defs.bzl", "kmp_klib")

# The Kotlin/Native targets of each module: the simulator, and the device.
TARGETS = ["ios_simulator_arm64", "ios_arm64"]

# The options that the app.kmp plugin sets through compilerOptions.
BASE_KOTLINC_OPTS = ["-g", "-enable-assertions", "-language-version", "2.5", "-progressive"]

_FRAGMENTS = ["commonMain", "nativeMain", "appleMain", "iosMain"]
_REFINES = ["nativeMain:commonMain", "appleMain:nativeMain", "iosMain:appleMain"]
_SQLDELIGHT = Label("//bazel/sqldelight:generator")
_METRO = Label("//bazel:metro")

def _kmp_module_impl(name, visibility, module_name, common_srcs, ios_srcs, sqldelight_srcs, sqldelight, metro, deps, maven_deps, opt_ins):
    srcs = {}
    for fragment, files in [("commonMain", common_srcs), ("iosMain", ios_srcs)]:
        if files:
            native.filegroup(name = "%s_%s" % (name, fragment), srcs = files)
            srcs[":%s_%s" % (name, fragment)] = fragment
    srcjars = {}
    for database, package_name in sqldelight.items():
        native.genrule(
            name = "%s_%s" % (name, database),
            srcs = sqldelight_srcs,
            outs = ["%s_%s.srcjar" % (name, database)],
            cmd = " ".join([
                "$(execpath %s)" % _SQLDELIGHT,
                "--package", package_name,
                "--class-name", database,
                "--module-name", name,
                "--dialect", "sqlite-3-25-dialect",
                "--source-folder", native.package_name() + "/src/commonMain/sqldelight",
                "--srcjar $@",
            ]),
            tools = [_SQLDELIGHT],
        )
        srcjars[":%s_%s" % (name, database)] = "commonMain"
    for target in TARGETS:
        kmp_klib(
            name = "%s_%s" % (name, target),
            srcs = srcs,
            srcjars = srcjars,
            fragments = _FRAGMENTS,
            refines = _REFINES,
            target = target,
            module_name = module_name,
            short_module_name = name,
            plugins = [_METRO] if metro else [],
            deps = [d.same_package_label("%s_%s" % (d.name, target)) for d in deps] +
                   [Label("@maven//%s:%s" % (target, m)) for m in maven_deps],
            kotlinc_opts = BASE_KOTLINC_OPTS + ["-opt-in=" + o for o in opt_ins],
            visibility = visibility,
        )

kmp_module = macro(
    doc = """A Kotlin Multiplatform module, as the app.kmp plugin and its scaffold {} flags set it up.

    Creates `name`_ios_simulator_arm64 and `name`_ios_arm64, the klibs of each target.
    """,
    implementation = _kmp_module_impl,
    attrs = {
        "module_name": attr.string(mandatory = True, configurable = False, doc = "The Gradle -module-name."),
        "common_srcs": attr.label_list(default = [], configurable = False, doc = "glob() of src/commonMain/kotlin."),
        "ios_srcs": attr.label_list(default = [], configurable = False, doc = "glob() of src/iosMain/kotlin."),
        "sqldelight_srcs": attr.label_list(default = [], configurable = False, doc = "glob() of src/commonMain/sqldelight."),
        "sqldelight": attr.string_dict(configurable = False, doc = "SQLDelight database name -> package."),
        "metro": attr.bool(default = False, configurable = False, doc = "scaffold { useMetro() }."),
        "deps": attr.label_list(default = [], configurable = False, doc = "The packages of the project modules this one depends on."),
        "maven_deps": attr.string_list(configurable = False, doc = "Maven artifacts, by their rules_jvm_external name."),
        "opt_ins": attr.string_list(configurable = False, doc = "scaffold { optIn(...) }."),
    },
)
