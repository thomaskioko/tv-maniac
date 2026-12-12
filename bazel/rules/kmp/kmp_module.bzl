"""kmp_module: the Bazel side of the app.kmp convention plugin of app-gradle-plugins."""

load("@rules_kmp//kotlin:defs.bzl", "kmp_klib")
load(":conventions.bzl", "BASE_KOTLINC_OPTS", "BASE_OPT_INS", "FRAGMENTS", "REFINES", "TARGETS")

visibility("//...")

def klib_name(name, target):
    """The name of the klib of module `name` for `target`."""
    return "%s_%s" % (name, target)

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

def _kmp_module_impl(name, visibility, module_name, srcs, deps, maven_deps, opt_ins, kotlinc_opts):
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
    for target in TARGETS:
        kmp_klib(
            name = klib_name(name, target),
            srcs = fragment_srcs,
            fragments = FRAGMENTS,
            refines = REFINES,
            target = target,
            module_name = module_name,
            short_module_name = name,
            deps = [klib_dep(dep, target) for dep in deps] +
                   [Label("@maven//%s:%s" % (target, maven_dep)) for maven_dep in maven_deps],
            kotlinc_opts = opts,
            visibility = visibility,
        )

kmp_module = macro(
    doc = """A Kotlin Multiplatform module, as the app.kmp plugin sets it up.

    Creates `name`_ios_simulator_arm64 and `name`_ios_arm64, the klibs of each target, with the
    convention options of conventions.bzl, and `name`_{fragment}, a filegroup with the sources of
    each fragment that has some.
    """,
    implementation = _kmp_module_impl,
    attrs = {
        "module_name": attr.string(mandatory = True, configurable = False, doc = "The Gradle -module-name, such as tv-maniac.core.logger:api."),
        "srcs": attr.label_keyed_string_dict(configurable = False, doc = "Source file -> fragment, such as {source: \"commonMain\" for source in glob([\"src/commonMain/kotlin/**/*.kt\"])}. The macro cannot call glob(), and sees only the files that it gets here."),
        "deps": attr.label_list(configurable = False, doc = "The module packages this one depends on, such as //core/logger/api."),
        "maven_deps": attr.string_list(configurable = False, doc = "Maven target names, such as org_jetbrains_kotlinx_kotlinx_coroutines_core."),
        "opt_ins": attr.string_list(configurable = False, doc = "Opt-ins beyond BASE_OPT_INS."),
        "kotlinc_opts": attr.string_list(configurable = False, doc = "Compiler arguments beyond BASE_KOTLINC_OPTS."),
    },
)
