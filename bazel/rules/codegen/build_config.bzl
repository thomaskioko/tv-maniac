"""BuildConfig.kt of a module, as the BuildConfig plugin of app-gradle-plugins writes it.

A repository rule, so the secret values never enter an action key or the disk cache: each one comes
from local.properties first, then from the environment variable of the same name, as in Gradle.
"""

visibility("//...")

def kotlin_string(value):
    """The Kotlin string literal of `value`, with the characters that Kotlin reads inside a string escaped."""
    return '"%s"' % value.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$").replace("\n", "\\n")

def build_config_source(package_name, strings, secrets, booleans, ints):
    """The text of BuildConfig.kt.

    Args:
      package_name: The Kotlin package of the BuildConfig object.
      strings: String field name -> its value.
      secrets: String field name -> its value, in the order that the fields are written.
      booleans: Boolean field name -> "true" or "false".
      ints: Int field name -> its value, as a string.
    """
    fields = []
    for name, value in strings.items():
        fields.append("    public const val %s: String = %s" % (name, kotlin_string(value)))
    for name, value in secrets.items():
        fields.append("    public const val %s: String = %s" % (name, kotlin_string(value)))
    for name, value in booleans.items():
        fields.append("    public const val %s: Boolean = %s" % (name, "true" if value == "true" else "false"))
    for name, value in ints.items():
        fields.append("    public const val %s: Int = %s" % (name, value))
    return "package %s\n\npublic object BuildConfig {\n%s\n}\n" % (package_name, "\n\n".join(fields))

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
    secrets = {name: local.get(name, rctx.getenv(name, "")) for name in rctx.attr.secrets}
    rctx.file("BuildConfig.kt", build_config_source(rctx.attr.package_name, rctx.attr.strings, secrets, rctx.attr.booleans, rctx.attr.ints))
    rctx.file("BUILD.bazel", 'exports_files(["BuildConfig.kt"])\n')

build_config = repository_rule(
    implementation = _build_config_impl,
    attrs = {
        "package_name": attr.string(mandatory = True, doc = "The Kotlin package of the BuildConfig object."),
        "strings": attr.string_dict(doc = "Fields with a literal value."),
        "secrets": attr.string_list(doc = "Fields read from local.properties, then from the environment variable of the same name."),
        "booleans": attr.string_dict(doc = "Boolean fields, as \"true\" or \"false\"."),
        "ints": attr.string_dict(doc = "Int fields, with the value as a string."),
    },
    doc = "Writes BuildConfig.kt of one module into an external repository.",
)

def _build_configs_impl(module_ctx):
    for module in module_ctx.modules:
        for repository in module.tags.repository:
            build_config(
                name = repository.name,
                package_name = repository.package_name,
                strings = repository.strings,
                secrets = repository.secrets,
                booleans = repository.booleans,
                ints = repository.ints,
            )

build_configs = module_extension(
    implementation = _build_configs_impl,
    tag_classes = {
        "repository": tag_class(
            attrs = {
                "name": attr.string(mandatory = True, doc = "The name of the repository."),
                "package_name": attr.string(mandatory = True, doc = "The Kotlin package of the BuildConfig object."),
                "strings": attr.string_dict(doc = "Fields with a literal value."),
                "secrets": attr.string_list(doc = "Fields read from local.properties, then from the environment variable of the same name."),
                "booleans": attr.string_dict(doc = "Boolean fields, as \"true\" or \"false\"."),
                "ints": attr.string_dict(doc = "Int fields, with the value as a string."),
            },
        ),
    },
    doc = "Declares the build_config repositories, so that MODULE.bazel can mark them as dev dependencies.",
)
