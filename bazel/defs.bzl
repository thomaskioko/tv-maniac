"""Macros the BUILD files of bazel/generate_build_files.py call: a module's klib, and a framework."""

load("@bazel_skylib//rules:write_file.bzl", "write_file")
load("@rules_apple//apple:resources.bzl", "apple_resource_bundle")
load("@rules_kmp//kotlin:defs.bzl", "kmp_klib", "kmp_ksp", "kmp_native_framework")

# The Kotlin/Native targets: the simulator, and the device. The generated BUILD files name the
# simulator klibs, and _on_target gives the device ones.
_TARGETS = ["ios_simulator_arm64", "ios_arm64"]

def _on_target(labels, target):
    """The labels of the klibs of `target`, from the simulator labels of the generated BUILD files."""
    return [l.replace("ios_simulator_arm64", target).replace("iossimulatorarm64", target.replace("_", "")) for l in labels]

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
        moko_resources = None,
        build_config = None):
    """The klib of the module in this package for each of _TARGETS, compiled as Gradle compiles it.

    Args:
      module_name: The Gradle -module-name, such as tv-maniac.core.locale:implementation.
      short_module_name: The Gradle project name.
      kotlinc_opts: The module's free compiler arguments and opt-ins.
      plugins: kmp_compiler_plugin targets.
      deps: The klib targets of the module's direct dependencies.
      ksp_processors: KSP processors over commonMain, as Gradle's kspCommonMainMetadata runs them.
      ksp_native_processors: KSP processors of the iOS simulator run (Gradle's kspIosSimulatorArm64).
      sqldelight: SQLDelight database name -> package; each runs the SQLDelight compiler on src/commonMain/sqldelight.
      moko_resources: The inputs of moko's generate task; the tool runs on src/commonMain/moko-resources.
      build_config: The module's BuildConfig.kt from bazel/build_config.bzl. It holds secrets, so
        the klib stays out of the cache.
    """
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
    if moko_resources:
        m = moko_resources
        native.genrule(
            name = "moko_resources",
            srcs = native.glob(["src/commonMain/moko-resources/**"]),
            outs = ["moko_common.srcjar", "moko_ios.srcjar", "moko_resources.zip"],
            cmd = " ".join([
                "$(execpath //bazel/moko:generator)",
                "--package", m["package_name"],
                "--class-name", m["class_name"],
                "--visibility", m["visibility"],
                "--strict-line-breaks", str(m["strict_line_breaks"]).lower(),
                "--bundle-id", m["bundle_id"],
                "--base-localization-region", m["base_localization_region"],
                "--resource-keys", str(m["resource_keys"]).lower(),
                "--resources-dir", native.package_name() + "/src/commonMain/moko-resources",
                "--common-srcjar $(location moko_common.srcjar)",
                "--ios-srcjar $(location moko_ios.srcjar)",
                "--resources-zip $(location moko_resources.zip)",
            ]),
            tools = ["//bazel/moko:generator"],
            visibility = ["//visibility:public"],
        )
        # The .lproj files of the zip, without Base.lproj, which the Xcode build also leaves out.
        lproj = []
        for xml in native.glob(["src/commonMain/moko-resources/*/*.xml"]):
            locale, kind = xml.split("/")[-2:]
            locale = m["base_localization_region"] if locale == "base" else locale
            extension = {"strings.xml": "strings", "plurals.xml": "stringsdict"}.get(kind)
            if extension:
                lproj.append("%s.lproj/Localizable.%s" % (locale, extension))
        native.genrule(
            name = "moko_lproj",
            srcs = [":moko_resources.zip"],
            outs = ["moko_lproj/" + f for f in lproj],
            cmd = "unzip -q -o $< %s -d $(RULEDIR)/moko_lproj" % " ".join(lproj),
        )
        # moko finds its strings by the bundle identifier, in any bundle inside the app.
        write_file(
            name = "moko_bundle_plist",
            out = "moko_bundle/Info.plist",
            content = [
                '<?xml version="1.0" encoding="UTF-8"?>',
                '<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">',
                '<plist version="1.0">',
                "<dict>",
                "    <key>CFBundleDevelopmentRegion</key>",
                "    <string>%s</string>" % m["base_localization_region"],
                "    <key>CFBundleIdentifier</key>",
                "    <string>%s</string>" % m["bundle_id"],
                "</dict>",
                "</plist>",
            ],
        )
        apple_resource_bundle(
            name = "moko_bundle",
            bundle_id = m["bundle_id"],
            infoplists = [":moko_bundle_plist"],
            bundle_name = native.package_name().replace("/", "_") + "_moko",
            resources = [":moko_lproj"],
            visibility = ["//visibility:public"],
        )
        srcjars[":moko_common.srcjar"] = "commonMain"
        srcjars[":moko_ios.srcjar"] = "iosMain"
    for target in _TARGETS:
        target_deps = _on_target(deps, target)
        target_srcjars = dict(srcjars)
        if ksp_processors:
            kmp_ksp(
                name = "ksp_common_" + target,
                mode = "common",
                target = target,
                srcs = files["commonMain"],
                deps = target_deps,
                processors = ksp_processors,
                module_name = module_name,
            )
            target_srcjars[":ksp_common_" + target] = "commonMain"
        if ksp_native_processors:
            kmp_ksp(
                name = "ksp_native_" + target,
                mode = "native",
                target = target,
                srcs = files["nativeMain"] + files["appleMain"] + files["iosMain"],
                common_srcs = files["commonMain"],
                srcjars = [":ksp_common_" + target] if ksp_processors else [],
                deps = target_deps,
                processors = ksp_native_processors,
                module_name = module_name,
            )
            target_srcjars[":ksp_native_" + target] = "iosMain"
        kmp_klib(
            name = target,
            srcs = srcs,
            srcjars = target_srcjars,
            fragments = _FRAGMENTS,
            refines = ["nativeMain:commonMain", "appleMain:nativeMain", "iosMain:appleMain"],
            target = target,
            module_name = module_name,
            short_module_name = short_module_name,
            plugins = plugins,
            deps = target_deps,
            kotlinc_opts = _BASE_KOTLINC_OPTS + kotlinc_opts,
            tags = ["no-cache"] if build_config else [],
            visibility = ["//visibility:public"],
        )

def ios_framework(name, static, bundle_id, kotlinc_opts = [], exports = []):
    """The framework `name` of the module in this package, as Gradle links its debug framework (release with -c opt).

    `name` is the device framework in an iOS device build, and the simulator one otherwise;
    `name`_ios_arm64 and `name`_ios_simulator_arm64 name each one.

    Args:
      name: The framework's base name.
      static: Whether the framework is static.
      bundle_id: The framework's bundle id.
      kotlinc_opts: The framework's link arguments.
      exports: The klib targets whose API the framework exports.
    """
    for target in _TARGETS:
        kmp_native_framework(
            name = "%s_%s" % (name, target),
            base_name = name,
            target = target,
            # The link runs on the Mac either way; the app builds the framework for the iOS platform.
            target_compatible_with = [],
            static = static,
            bundle_id = bundle_id,
            deps = [":" + target],
            exports = _on_target(exports, target),
            # -c opt links the release framework (-opt) with the release arguments of
            # ios-framework/build.gradle.kts, which the debug model of the generator does not have.
            kotlinc_opts = select({
                "//bazel:opt": [o for o in kotlinc_opts if o != "-Xadd-light-debug=enable"] + ["-Xbinary=smallBinary=true"],
                "//conditions:default": kotlinc_opts,
            }),
            release = select({"//bazel:opt": True, "//conditions:default": False}),
            visibility = ["//visibility:public"],
        )
    native.alias(
        name = name,
        actual = select({
            "//bazel:ios_device": ":%s_ios_arm64" % name,
            "//conditions:default": ":%s_ios_simulator_arm64" % name,
        }),
        visibility = ["//visibility:public"],
    )
