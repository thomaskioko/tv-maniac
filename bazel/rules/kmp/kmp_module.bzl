"""kmp_module: the Bazel side of the app.kmp convention plugin of app-gradle-plugins."""

load("@bazel_skylib//rules:write_file.bzl", "write_file")
load("@rules_apple//apple:resources.bzl", "apple_resource_bundle")
load("@rules_kmp//kotlin:defs.bzl", "kmp_klib", "kmp_ksp")
load("//bazel/rules/codegen/moko:settings.bzl", "MOKO_BOOLEANS", "MOKO_DEFAULTS", "MOKO_RESOURCES_FOLDER", "MOKO_SETTING_KEYS", "MOKO_VISIBILITIES")
load("//bazel/rules/codegen/sqldelight:dialects.bzl", "SQLDELIGHT_DIALECTS")
load(":conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "LANGUAGE_VERSION", "REFINES", "TARGETS")

visibility("//...")

_METRO = Label("//bazel/rules/plugins:metro")
_SERIALIZATION = Label("//bazel/rules/plugins:serialization")
_SQLDELIGHT = Label("//bazel/rules/codegen/sqldelight:generator")
_MOKO = Label("//bazel/rules/codegen/moko:generator")

def klib_name(name, target):
    """The name of the klib of module `name` for `target`."""
    return "%s_%s" % (name, target)

def ksp_name(name, mode, target):
    """The name of the KSP run of module `name` over the sources of `mode` (common or native) for `target`."""
    return "%s_ksp_%s_%s" % (name, mode, target)

def klib_dep(dep, target):
    """The klib of the module `dep` (a Label such as //a/b) for `target`, which is //a/b:b_{target}."""
    return dep.same_package_label(klib_name(dep.name, target))

def _options(args):
    """Splits compiler arguments into options: an argument that starts with -, and the arguments after it that do not."""
    options = []
    for arg in args:
        if arg.startswith("-") or not options:
            options.append([arg])
        else:
            options[-1].append(arg)
    return options

def merge_kotlinc_opts(opt_ins, kotlinc_opts):
    """BASE_KOTLINC_OPTS, then -opt-in= for BASE_OPT_INS and `opt_ins`, then `kotlinc_opts`, with no repeats.

    An option and its operand count as one, so `-api-version 2.5` stays when `-language-version 2.5` came first.
    """
    merged = {}
    for args in [BASE_KOTLINC_OPTS, ["-opt-in=" + opt_in for opt_in in BASE_OPT_INS + opt_ins], kotlinc_opts]:
        for option in _options(args):
            merged[tuple(option)] = True
    return [arg for option in merged for arg in option]

def group_srcs(srcs):
    """Groups the `srcs` of kmp_module (file -> fragment) by fragment.

    Returns:
      A struct. `groups` maps each fragment of FRAGMENTS that has files to its files, in the order
      of FRAGMENTS. `unknown` lists the (file, fragment) pairs of a fragment that is not in FRAGMENTS.
    """
    files = {}
    unknown = []
    for src, fragment in srcs.items():
        if fragment in FRAGMENTS:
            files.setdefault(fragment, []).append(src)
        else:
            unknown.append((src, fragment))
    return struct(groups = {fragment: files[fragment] for fragment in FRAGMENTS if fragment in files}, unknown = unknown)

def sqldelight_databases_error(sqldelight):
    """The error of a `sqldelight` with more than one database, which share one source folder, or None."""
    if len(sqldelight) > 1:
        return "sqldelight has %s, and the generator takes one database for each module" % ", ".join(sqldelight.keys())
    return None

def sqldelight_dialect_error(dialect):
    """The error of a `sqldelight_dialect` that the generator has no jar for, or None."""
    if dialect not in SQLDELIGHT_DIALECTS:
        return "sqldelight_dialect %s is not one of %s" % (dialect, SQLDELIGHT_DIALECTS)
    return None

def moko_settings(moko):
    """The settings of the moko generator: `moko` over the Gradle defaults, and bundle_id as package_name.main unless it is set."""
    settings = dict(MOKO_DEFAULTS)
    settings["bundle_id"] = moko["package_name"] + ".main"
    settings.update(moko)
    return settings

def moko_error(moko, moko_srcs, package):
    """The error of `moko` and `moko_srcs` (labels in `package`) that the generator cannot run on, or None."""
    if not moko:
        return "moko_srcs needs moko" if moko_srcs else None
    unknown = [key for key in moko if key not in MOKO_SETTING_KEYS]
    if unknown:
        return "moko has %s, and the settings are %s" % (", ".join(unknown), ", ".join(MOKO_SETTING_KEYS))
    if "package_name" not in moko:
        return "moko needs package_name, as resourcesPackage of multiplatformResources"
    settings = moko_settings(moko)
    if settings["visibility"] not in MOKO_VISIBILITIES:
        return "moko visibility %s is not one of %s" % (settings["visibility"], MOKO_VISIBILITIES)
    for key in ["strict_line_breaks", "resource_keys"]:
        if settings[key] not in MOKO_BOOLEANS:
            return "moko %s is %s, and a Bazel string dict holds \"true\" or \"false\"" % (key, settings[key])
    if settings["resource_keys"] == "true" and settings["class_name"] != "MR":
        return "moko class_name is %s, and resource_keys \"true\" writes key classes over MR" % settings["class_name"]
    if not moko_srcs:
        return "moko needs moko_srcs, the files of %s" % MOKO_RESOURCES_FOLDER
    for src in moko_srcs:
        parts = src.name.split("/")
        in_folder = src.package == package and src.name.startswith(MOKO_RESOURCES_FOLDER + "/") and len(parts) == len(MOKO_RESOURCES_FOLDER.split("/")) + 2
        if not in_folder or not _moko_resource_kind(parts[-1]):
            return "moko_srcs has %s, and the generator takes only strings*.xml and plurals*.xml in %s/{locale}/ of this package" % (src, MOKO_RESOURCES_FOLDER)
    return None

def _moko_resource_kind(file_name):
    """The Apple file that a moko resource file becomes (strings or stringsdict), or None."""
    if not file_name.endswith(".xml"):
        return None
    if file_name.startswith("strings"):
        return "strings"
    return "stringsdict" if file_name.startswith("plurals") else None

def moko_lproj_files(moko_srcs, base_localization_region):
    """The files of the resource bundle, such as en.lproj/Localizable.strings, for the locales of `moko_srcs`. base is the base region, and pt-rBR is pt-BR."""
    lproj_files = {}
    for src in moko_srcs:
        locale, file_name = src.name.split("/")[-2:]
        extension = _moko_resource_kind(file_name)
        region = base_localization_region if locale == "base" else locale.replace("-r", "-")
        lproj_files["%s.lproj/Localizable.%s" % (region, extension)] = True
    return sorted(lproj_files)

def moko_info_plist(bundle_id, base_localization_region):
    """The lines of the Info.plist of the resource bundle, which moko finds its strings by."""
    return [
        '<?xml version="1.0" encoding="UTF-8"?>',
        '<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">',
        '<plist version="1.0">',
        "<dict>",
        "    <key>CFBundleDevelopmentRegion</key>",
        "    <string>%s</string>" % base_localization_region,
        "    <key>CFBundleIdentifier</key>",
        "    <string>%s</string>" % bundle_id,
        "</dict>",
        "</plist>",
    ]

def _kmp_module_impl(
        name,
        visibility,
        module_name,
        srcs,
        deps,
        maven_deps,
        metro,
        serialization,
        ksp,
        ksp_native,
        sqldelight,
        sqldelight_srcs,
        sqldelight_dialect,
        moko,
        moko_srcs,
        build_config,
        opt_ins,
        kotlinc_opts):
    sqldelight_error = sqldelight_databases_error(sqldelight) or sqldelight_dialect_error(sqldelight_dialect)
    if sqldelight_error:
        fail("%s: %s" % (name, sqldelight_error))
    moko_failure = moko_error(moko, moko_srcs, native.package_name())
    if moko_failure:
        fail("%s: %s" % (name, moko_failure))
    grouped = group_srcs(srcs)
    if grouped.unknown:
        src, fragment = grouped.unknown[0]
        fail("%s: %s is in fragment %s, and the fragments are %s" % (name, src, fragment, FRAGMENTS))
    fragment_srcs = {}
    for fragment, files in grouped.groups.items():
        group = "%s_%s" % (name, fragment)
        native.filegroup(name = group, srcs = files)
        fragment_srcs[":" + group] = fragment
    if build_config:
        fragment_srcs[build_config] = "commonMain"
    opts = merge_kotlinc_opts(opt_ins, kotlinc_opts)
    plugins = ([_METRO] if metro else []) + ([_SERIALIZATION] if serialization else [])
    common_srcs = [fragment_src for fragment_src, fragment in fragment_srcs.items() if fragment == "commonMain"]
    native_srcs = [fragment_src for fragment_src, fragment in fragment_srcs.items() if fragment != "commonMain"]
    sqldelight_srcjars = {}
    for database, package_name in sqldelight.items():
        generator_name = "%s_%s" % (name, database)
        native.genrule(
            name = generator_name,
            srcs = sqldelight_srcs,
            outs = [generator_name + ".srcjar"],
            cmd = " ".join([
                "$(execpath %s)" % _SQLDELIGHT,
                "--package",
                package_name,
                "--class-name",
                database,
                "--module-name",
                name,
                "--dialect",
                sqldelight_dialect,
                "--source-folder",
                native.package_name() + "/src/commonMain/sqldelight",
                "--srcjar",
                "$@",
            ]),
            tools = [_SQLDELIGHT],
            visibility = visibility,
        )
        sqldelight_srcjars[":" + generator_name] = "commonMain"
    moko_srcjars = {}
    if moko:
        settings = moko_settings(moko)
        moko_name = name + "_moko"
        common_srcjar = moko_name + "_common.srcjar"
        ios_srcjar = moko_name + "_ios.srcjar"
        resources_zip = moko_name + "_resources.zip"
        native.genrule(
            name = moko_name,
            srcs = moko_srcs,
            outs = [common_srcjar, ios_srcjar, resources_zip],
            cmd = " ".join([
                "$(execpath %s)" % _MOKO,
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
                native.package_name() + "/" + MOKO_RESOURCES_FOLDER,
                "--common-srcjar",
                "$(location %s)" % common_srcjar,
                "--ios-srcjar",
                "$(location %s)" % ios_srcjar,
                "--resources-zip",
                "$(location %s)" % resources_zip,
            ]),
            tools = [_MOKO],
            visibility = visibility,
        )
        moko_srcjars[":" + common_srcjar] = "commonMain"
        moko_srcjars[":" + ios_srcjar] = "iosMain"
        lproj_name = moko_name + "_lproj"
        lproj_files = moko_lproj_files(moko_srcs, settings["base_localization_region"])
        native.genrule(
            name = lproj_name,
            srcs = [":" + resources_zip],
            outs = [lproj_name + "/" + lproj_file for lproj_file in lproj_files],
            cmd = "unzip -q -o $< %s -d $(RULEDIR)/%s" % (" ".join(lproj_files), lproj_name),
            visibility = visibility,
        )
        plist_name = moko_name + "_bundle_plist"
        write_file(
            name = plist_name,
            out = plist_name + "/Info.plist",
            content = moko_info_plist(settings["bundle_id"], settings["base_localization_region"]),
            visibility = visibility,
        )
        apple_resource_bundle(
            name = moko_name + "_bundle",
            bundle_name = native.package_name().replace("/", "_") + "_moko",
            infoplists = [":" + plist_name],
            resources = [":" + lproj_name],
            visibility = visibility,
        )
    no_cache_tags = ["no-cache"] if build_config else []
    for target in TARGETS:
        target_deps = [klib_dep(dep, target) for dep in deps] + [Label("@maven//%s:%s" % (target, maven_dep)) for maven_dep in maven_deps]
        srcjars = dict(sqldelight_srcjars)
        srcjars.update(moko_srcjars)
        if ksp:
            ksp_common_name = ksp_name(name, "common", target)
            kmp_ksp(
                name = ksp_common_name,
                mode = "common",
                target = target,
                srcs = common_srcs,
                deps = target_deps,
                processors = ksp,
                language_version = LANGUAGE_VERSION,
                module_name = module_name,
                tags = no_cache_tags,
                visibility = visibility,
            )
            srcjars[":" + ksp_common_name] = "commonMain"
        if ksp_native:
            ksp_native_name = ksp_name(name, "native", target)
            kmp_ksp(
                name = ksp_native_name,
                mode = "native",
                target = target,
                srcs = native_srcs,
                common_srcs = common_srcs,
                srcjars = [":" + ksp_name(name, "common", target)] if ksp else [],
                deps = target_deps,
                processors = ksp_native,
                language_version = LANGUAGE_VERSION,
                module_name = module_name,
                tags = no_cache_tags,
                visibility = visibility,
            )
            srcjars[":" + ksp_native_name] = "iosMain"
        kmp_klib(
            name = klib_name(name, target),
            srcs = fragment_srcs,
            srcjars = srcjars,
            fragments = FRAGMENTS,
            refines = REFINES,
            target = target,
            module_name = module_name,
            short_module_name = name,
            deps = target_deps,
            plugins = plugins,
            kotlinc_opts = opts,
            tags = no_cache_tags,
            visibility = visibility,
        )

kmp_module = macro(
    doc = """A Kotlin Multiplatform module, as the app.kmp plugin sets it up.

    Creates `name`_ios_simulator_arm64 and `name`_ios_arm64, the klibs of each target, with the
    convention options of conventions.bzl, and `name`_{fragment}, a filegroup with the sources of
    each fragment that has some. With `ksp` it also creates `name`_ksp_common_{target}, and with
    `ksp_native` `name`_ksp_native_{target}. The klib compiles their srcjars as commonMain and iosMain sources.
    With `sqldelight` it creates `name`_{database}, a genrule that runs the SQLDelight generator over the files of
    `sqldelight_srcs`, and the klib compiles its srcjar as commonMain sources.
    With `moko` it creates `name`_moko, a genrule that runs the moko-resources generator over the files of `moko_srcs`,
    and the klib compiles its common and iOS srcjars as commonMain and iosMain sources. It also creates
    `name`_moko_bundle, an apple_resource_bundle with one .lproj folder for each locale of `moko_srcs`.
    With `build_config` the klib compiles that file as a commonMain source, and the klib and the KSP targets carry the no-cache tag, because the file holds secrets.
    """,
    implementation = _kmp_module_impl,
    attrs = {
        "module_name": attr.string(mandatory = True, configurable = False, doc = "The Gradle -module-name, such as tv-maniac.core.logger:api."),
        "srcs": attr.label_keyed_string_dict(configurable = False, doc = "Source file -> fragment, such as {source: \"commonMain\" for source in glob([\"src/commonMain/kotlin/**/*.kt\"])}. The macro cannot call glob(), and sees only the files that it gets here."),
        "deps": attr.label_list(configurable = False, doc = "The module packages this one depends on, such as //core/logger/api."),
        "maven_deps": attr.string_list(configurable = False, doc = "Maven target names, such as org_jetbrains_kotlinx_kotlinx_coroutines_core."),
        "metro": attr.bool(configurable = False, doc = "Compile with the Metro compiler plugin, as scaffold { useMetro() } does."),
        "serialization": attr.bool(configurable = False, doc = "Compile with the kotlinx.serialization compiler plugin, as scaffold { useSerialization() } does."),
        "ksp": attr.label_list(configurable = False, doc = "KSP processors that run over commonMain, such as @maven//tools:io_github_thomaskioko_gradle_plugins_codegen_processor."),
        "ksp_native": attr.label_list(configurable = False, doc = "KSP processors that run over the native, apple and iOS fragments, and see commonMain."),
        "sqldelight": attr.string_dict(configurable = False, doc = "SQLDelight database class -> its package, as sqldelight { databases { create(...) } } sets it. At most one database, because they would share the source folder."),
        "sqldelight_srcs": attr.label_list(configurable = False, doc = "The files of src/commonMain/sqldelight, such as glob([\"src/commonMain/sqldelight/**\"]). The macro cannot call glob()."),
        "sqldelight_dialect": attr.string(default = "sqlite_3_25", configurable = False, doc = "The SQLDelight dialect, as dialect(...) sets it: sqlite_3_25 is libs.sqldelight.dialect. One of SQLDELIGHT_DIALECTS."),
        "moko": attr.string_dict(configurable = False, doc = "The moko-resources settings, see settings.bzl: package_name (resourcesPackage, required), class_name, visibility and base_localization_region of multiplatformResources, strict_line_breaks (the Gradle property moko.resources.strictLineBreaks), bundle_id (package_name.main unless set) and resource_keys (the generateMokoStrings task of the convention plugin; \"true\" when consumers read the module through StringResourceKey, and only with class_name MR). The other defaults are MOKO_DEFAULTS. A Bazel string dict holds booleans as \"true\" and \"false\"."),
        "moko_srcs": attr.label_list(configurable = False, doc = "The files of src/commonMain/moko-resources, such as glob([\"src/commonMain/moko-resources/**\"]): strings*.xml and plurals*.xml in a folder for each locale, and base for the base region. The macro cannot call glob()."),
        "build_config": attr.label(allow_single_file = [".kt"], configurable = False, doc = "The BuildConfig.kt of the build_config repository rule, such as @build_config_core_appconfig_implementation//:BuildConfig.kt. It holds secrets, so each klib and each KSP target gets the no-cache tag."),
        "opt_ins": attr.string_list(configurable = False, doc = "Opt-ins beyond BASE_OPT_INS."),
        "kotlinc_opts": attr.string_list(configurable = False, doc = "Compiler arguments beyond BASE_KOTLINC_OPTS."),
    },
)
