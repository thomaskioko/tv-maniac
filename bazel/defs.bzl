"""The ios_simulator_arm64 klib of a Gradle module, compiled as its Gradle compileKotlinIosSimulatorArm64 does."""

load("@rules_kmp//kotlin:defs.bzl", "kmp_klib")

# The options the app-gradle-plugins conventions give every Kotlin/Native compile.
_KOTLINC_OPTS = [
    "-g",
    "-enable-assertions",
    "-language-version",
    "2.5",
    "-progressive",
    "-Xconsistent-data-class-copy-visibility",
    "-Xcontext-sensitive-resolution",
    "-Xreturn-value-checker=check",
    "-Xexplicit-api=strict",
    "-opt-in=kotlin.time.ExperimentalTime",
    "-opt-in=kotlin.uuid.ExperimentalUuidApi",
    "-opt-in=kotlinx.cinterop.ExperimentalForeignApi",
    "-opt-in=kotlinx.cinterop.BetaInteropApi",
    "-Xallocator=custom",
    "-Xadd-light-debug=enable",
]

def ios_klib(module_name, short_module_name = "implementation", opt_ins = [], deps = []):
    """The klib target ios_simulator_arm64 of the module in this package, with Metro.

    Args:
      module_name: The Gradle -module-name, such as tv-maniac.core.locale:implementation.
      short_module_name: The Gradle project name.
      opt_ins: The module's own scaffold optIn(...) values.
      deps: The klib targets of the module's dependencies.
    """
    srcs = {}
    for fragment in ["commonMain", "iosMain"]:
        files = native.glob(["src/%s/kotlin/**/*.kt" % fragment], allow_empty = True)
        if files:
            native.filegroup(name = fragment, srcs = files)
            srcs[":" + fragment] = fragment
    kmp_klib(
        name = "ios_simulator_arm64",
        srcs = srcs,
        fragments = ["commonMain", "nativeMain", "appleMain", "iosMain"],
        refines = ["nativeMain:commonMain", "appleMain:nativeMain", "iosMain:appleMain"],
        target = "ios_simulator_arm64",
        module_name = module_name,
        short_module_name = short_module_name,
        plugins = ["//bazel:metro"],
        deps = deps,
        kotlinc_opts = _KOTLINC_OPTS + ["-opt-in=" + o for o in opt_ins],
        visibility = ["//visibility:public"],
    )
