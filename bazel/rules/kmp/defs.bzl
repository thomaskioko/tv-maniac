"""The rules of tv-maniac that BUILD files load."""

load(":kmp_framework.bzl", _kmp_framework = "kmp_framework")
load(":kmp_module.bzl", _kmp_module = "kmp_module")

visibility("//...")

kmp_framework = _kmp_framework
kmp_module = _kmp_module
