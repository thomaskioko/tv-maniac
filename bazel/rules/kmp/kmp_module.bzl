"""kmp_module: the Bazel side of the app.kmp convention plugin of app-gradle-plugins."""

load("@rules_kmp//kotlin:defs.bzl", "kmp_klib", "kmp_ksp")
load("//bazel/rules/codegen/sqldelight:dialects.bzl", "SQLDELIGHT_DIALECTS")
load(":conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "LANGUAGE_VERSION", "REFINES", "TARGETS")

visibility("//...")

_METRO = Label("//bazel/rules/plugins:metro")
_SERIALIZATION = Label("//bazel/rules/plugins:serialization")
_SQLDELIGHT = Label("//bazel/rules/codegen/sqldelight:generator")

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
        opt_ins,
        kotlinc_opts):
    sqldelight_error = sqldelight_databases_error(sqldelight) or sqldelight_dialect_error(sqldelight_dialect)
    if sqldelight_error:
        fail("%s: %s" % (name, sqldelight_error))
    grouped = group_srcs(srcs)
    if grouped.unknown:
        src, fragment = grouped.unknown[0]
        fail("%s: %s is in fragment %s, and the fragments are %s" % (name, src, fragment, FRAGMENTS))
    fragment_srcs = {}
    for fragment, files in grouped.groups.items():
        group = "%s_%s" % (name, fragment)
        native.filegroup(name = group, srcs = files)
        fragment_srcs[":" + group] = fragment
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
    for target in TARGETS:
        target_deps = [klib_dep(dep, target) for dep in deps] + [Label("@maven//%s:%s" % (target, maven_dep)) for maven_dep in maven_deps]
        srcjars = dict(sqldelight_srcjars)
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
        "opt_ins": attr.string_list(configurable = False, doc = "Opt-ins beyond BASE_OPT_INS."),
        "kotlinc_opts": attr.string_list(configurable = False, doc = "Compiler arguments beyond BASE_KOTLINC_OPTS."),
    },
)
