"""The rules of tv-maniac that BUILD files load."""

load(":kmp_module.bzl", _kmp_module = "kmp_module")

visibility("//...")

kmp_module = _kmp_module
