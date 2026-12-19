"""The kmp_module of the fixture tree: the boolean attributes are the compiler plugins a module can enable."""

visibility("//...")

kmp_module = macro(
    implementation = lambda name, **kwargs: None,
    attrs = {
        "deps": attr.label_list(configurable = False),
        "empty": attr.bool(configurable = False),
        "metro": attr.bool(configurable = False),
        "serialization": attr.bool(configurable = False),
    },
)
