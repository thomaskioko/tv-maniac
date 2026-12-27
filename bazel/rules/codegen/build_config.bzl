"""Forward existing BUILD labels to the pinned app rules."""

load(
    "@app_bazel_rules//bazel/rules/codegen:build_config.bzl",
    _build_config = "build_config",
)

build_config = _build_config
