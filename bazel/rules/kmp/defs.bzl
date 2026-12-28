"""Forward existing BUILD labels to the pinned app rules."""

load(
    "@app_bazel_rules//bazel/rules/kmp:defs.bzl",
    _kmp_module = "kmp_module",
    _kmp_framework = "kmp_framework",
)

kmp_module = _kmp_module
kmp_framework = _kmp_framework
