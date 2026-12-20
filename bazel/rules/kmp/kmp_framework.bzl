"""kmp_framework: the Bazel side of the framework block of a Gradle module that links an Apple framework."""

load("@rules_kmp//kotlin:defs.bzl", "kmp_native_framework")
load(":conventions.bzl", "TARGETS")
load(":kmp_module.bzl", "klib_dep", "klib_name")

visibility("//...")

_OPT = Label("//bazel/rules:opt")
_IOS_DEVICE = Label("//bazel/rules:ios_device")

def export_error(export):
    """The error of an `export` that is neither a // label nor the name of a Maven target, or None."""
    if not export.startswith("//") and (":" in export or "/" in export or "." in export or export.startswith("@")):
        return "exports has %s, which is neither a module label such as //core/logger/api nor the name of a Maven target such as com_arkivanov_decompose_decompose" % export
    return None

def export_dep(export, target):
    """The klib of `export` for `target`: a module label such as //a/b, or the platform artifact of a Maven library, such as com_arkivanov_decompose_decompose_iosarm64, which holds its klib files."""
    error = export_error(export)
    if error:
        fail(error)
    if export.startswith("//"):
        return klib_dep(Label(export), target)
    return Label("@maven//%s:%s_%s" % (target, export, target.replace("_", "")))

def _kmp_framework_impl(name, visibility, module, static, bundle_id, link_opts, release_link_opts, exports, tags):
    for target in TARGETS:
        kmp_native_framework(
            name = "%s_%s" % (name, target),
            base_name = name,
            target = target,
            target_compatible_with = [],
            static = static,
            bundle_id = bundle_id,
            deps = [":" + klib_name(module, target)],
            exports = [export_dep(export, target) for export in exports],
            kotlinc_opts = select({_OPT: release_link_opts, "//conditions:default": link_opts}),
            release = select({_OPT: True, "//conditions:default": False}),
            tags = tags,
            visibility = visibility,
        )
    native.alias(
        name = name,
        actual = select({
            _IOS_DEVICE: ":%s_ios_arm64" % name,
            "//conditions:default": ":%s_ios_simulator_arm64" % name,
        }),
        tags = tags,
        visibility = visibility,
    )

kmp_framework = macro(
    doc = """An Apple framework of a kmp_module, as the framework block of the Gradle module links it.

    Creates `name`_ios_simulator_arm64 and `name`_ios_arm64, the framework of each target, and `name`, an alias
    for the device framework in an iOS device build (`//bazel/rules:ios_device`) and the simulator one otherwise.
    With -c opt each framework links with the release options.
    """,
    implementation = _kmp_framework_impl,
    attrs = {
        "module": attr.string(mandatory = True, configurable = False, doc = "The name of the kmp_module in this package that the framework includes."),
        "static": attr.bool(mandatory = True, configurable = False, doc = "Whether the framework is static."),
        "bundle_id": attr.string(mandatory = True, configurable = False, doc = "The bundle id of the framework, as -Xbinary=bundleId."),
        "link_opts": attr.string_list(configurable = False, doc = "The link arguments of the debug framework in the Gradle model."),
        "release_link_opts": attr.string_list(configurable = False, doc = "The link arguments of the release framework in the Gradle model. A -c opt build uses them in place of link_opts."),
        "tags": attr.string_list(configurable = False, doc = "The tags of every target of the macro."),
        "exports": attr.string_list(configurable = False, doc = "The libraries whose API the framework exports: a module label such as //core/logger/api, or the name of a Maven target such as com_arkivanov_decompose_decompose, whose platform artifact for each target (com_arkivanov_decompose_decompose_iosarm64) the framework exports."),
    },
)
