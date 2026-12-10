"""BuildConfig.kt of a module, as the BuildConfig plugin of app-gradle-plugins writes it.

A repository rule, so the secret values never enter an action key or the disk cache: each one comes
from local.properties first, then from the environment variable of the same name, as in Gradle.
"""

def _kotlin_string(value):
    return '"%s"' % value.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$").replace("\n", "\\n")

def _local_properties(rctx):
    path = rctx.workspace_root.get_child("local.properties")
    rctx.watch(path)
    values = {}
    if not path.exists:
        return values
    for line in rctx.read(path).splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values

def _build_config_impl(rctx):
    local = _local_properties(rctx)
    fields = []
    for name, value in rctx.attr.strings.items():
        fields.append("    public const val %s: String = %s" % (name, _kotlin_string(value)))
    for name in rctx.attr.secrets:
        value = local.get(name, rctx.getenv(name, ""))
        fields.append("    public const val %s: String = %s" % (name, _kotlin_string(value)))
    for name, value in rctx.attr.booleans.items():
        fields.append("    public const val %s: Boolean = %s" % (name, "true" if value == "true" else "false"))
    for name, value in rctx.attr.ints.items():
        fields.append("    public const val %s: Int = %s" % (name, value))
    rctx.file("BuildConfig.kt", "package %s\n\npublic object BuildConfig {\n%s\n}\n" % (rctx.attr.package_name, "\n\n".join(fields)))
    rctx.file("BUILD.bazel", 'exports_files(["BuildConfig.kt"])\n')

build_config = repository_rule(
    implementation = _build_config_impl,
    attrs = {
        "package_name": attr.string(mandatory = True),
        "strings": attr.string_dict(doc = "Fields with a literal value."),
        "secrets": attr.string_list(doc = "Fields read from local.properties or the environment."),
        "booleans": attr.string_dict(doc = "Boolean fields, as true or false."),
        "ints": attr.string_dict(),
    },
)
