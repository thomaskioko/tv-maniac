"""Macros the BUILD files of bazel/generate_build_files.py call: a module's klib, and a framework."""

load("@rules_kmp//kotlin:defs.bzl", "kmp_klib", "kmp_ksp", "kmp_native_framework")

_TARGET = "ios_simulator_arm64"

# Gradle passes these from compilerOptions, not freeCompilerArgs, so the Gradle model has no list of them.
_BASE_KOTLINC_OPTS = [
    "-g",
    "-enable-assertions",
    "-language-version",
    "2.5",
    "-progressive",
]

# The source sets of an iOS simulator compile; kmp_klib adds the leaf iosSimulatorArm64Main itself.
_FRAGMENTS = ["commonMain", "nativeMain", "appleMain", "iosMain"]

def ios_klib(
        module_name,
        short_module_name,
        kotlinc_opts = [],
        plugins = [],
        deps = [],
        ksp_processors = [],
        ksp_native_processors = [],
        sqldelight = {},
        moko_resources = False,
        build_config = None):
    """The ios_simulator_arm64 klib of the module in this package, compiled as Gradle compiles it.

    Args:
      module_name: The Gradle -module-name, such as tv-maniac.core.locale:implementation.
      short_module_name: The Gradle project name.
      kotlinc_opts: The module's free compiler arguments and opt-ins.
      plugins: kmp_compiler_plugin targets.
      deps: The klib targets of the module's direct dependencies.
      ksp_processors: KSP processors over commonMain, as Gradle's kspCommonMainMetadata runs them.
      ksp_native_processors: KSP processors of the iOS simulator run (Gradle's kspIosSimulatorArm64).
      sqldelight: SQLDelight database name -> package; each runs the SQLDelight compiler on src/commonMain/sqldelight.
      moko_resources: Whether the module has moko-resources.
      build_config: The module's BuildConfig.kt from bazel/build_config.bzl. It holds secrets, so
        the klib stays out of the cache.
    """
    for name, used in [("moko_resources", moko_resources)]:
        if used:
            fail("%s is not supported yet" % name)
    srcs, files = {}, {}
    for fragment in _FRAGMENTS:
        files[fragment] = native.glob(["src/%s/kotlin/**/*.kt" % fragment], allow_empty = True)
        if files[fragment]:
            native.filegroup(name = fragment, srcs = files[fragment])
            srcs[":" + fragment] = fragment
    if build_config:
        srcs[build_config] = "commonMain"
    srcjars = {}
    sqldelight_srcs = native.glob(["src/commonMain/sqldelight/**"], allow_empty = True)
    for database, package_name in sqldelight.items():
        native.genrule(
            name = database,
            srcs = sqldelight_srcs,
            outs = [database + ".srcjar"],
            cmd = " ".join([
                "$(execpath //bazel/sqldelight:generator)",
                "--package", package_name,
                "--class-name", database,
                "--module-name", native.package_name().split("/")[-1],
                "--dialect", "sqlite-3-25-dialect",
                "--source-folder", native.package_name() + "/src/commonMain/sqldelight",
                "--srcjar $@",
            ]),
            tools = ["//bazel/sqldelight:generator"],
        )
        srcjars[":" + database] = "commonMain"
    if ksp_processors:
        kmp_ksp(
            name = "ksp_common",
            mode = "common",
            target = _TARGET,
            srcs = files["commonMain"],
            deps = deps,
            processors = ksp_processors,
            module_name = module_name,
        )
        srcjars[":ksp_common"] = "commonMain"
    if ksp_native_processors:
        kmp_ksp(
            name = "ksp_native",
            mode = "native",
            target = _TARGET,
            srcs = files["nativeMain"] + files["appleMain"] + files["iosMain"],
            common_srcs = files["commonMain"],
            srcjars = [":ksp_common"] if ksp_processors else [],
            deps = deps,
            processors = ksp_native_processors,
            module_name = module_name,
        )
        srcjars[":ksp_native"] = "iosMain"
    kmp_klib(
        name = _TARGET,
        srcs = srcs,
        srcjars = srcjars,
        fragments = _FRAGMENTS,
        refines = ["nativeMain:commonMain", "appleMain:nativeMain", "iosMain:appleMain"],
        target = _TARGET,
        module_name = module_name,
        short_module_name = short_module_name,
        plugins = plugins,
        deps = deps,
        kotlinc_opts = _BASE_KOTLINC_OPTS + kotlinc_opts,
        tags = ["no-cache"] if build_config else [],
        visibility = ["//visibility:public"],
    )

def ios_framework(name, static, bundle_id, kotlinc_opts = [], exports = []):
    """The framework `name` of the module in this package, as Gradle links its debug framework.

    Args:
      name: The framework's base name.
      static: Whether the framework is static.
      bundle_id: The framework's bundle id.
      kotlinc_opts: The framework's link arguments.
      exports: The klib targets whose API the framework exports.
    """
    kmp_native_framework(
        name = name,
        base_name = name,
        target = _TARGET,
        static = static,
        bundle_id = bundle_id,
        deps = [":" + _TARGET],
        exports = exports,
        kotlinc_opts = kotlinc_opts,
        visibility = ["//visibility:public"],
    )
