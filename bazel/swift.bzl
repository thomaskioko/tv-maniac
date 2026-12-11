"""Macros for the Swift packages of ios/Packages, as SwiftPM builds them in a Debug build."""

load("@bazel_skylib//rules:write_file.bzl", "write_file")
load("@rules_apple//apple:ios.bzl", "ios_unit_test")
load("@rules_apple//apple:resources.bzl", "apple_resource_bundle")
load("@rules_swift//swift:swift_library.bzl", "swift_library")

MINIMUM_OS_VERSION = "26.0"

# The fastlane TEST_DEVICE and TEST_OS.
TEST_DEVICE = "iPhone 17 Pro"
TEST_OS = "26.5"

# SwiftPM's Debug build: the DEBUG condition, and the language mode of the manifests.
SWIFT_COPTS = ["-DDEBUG", "-swift-version", "5"]

def _bundle_accessor(name, bundle_name):
    """Bundle.module, as SwiftPM generates it for a target with resources."""
    write_file(
        name = name,
        out = name + ".swift",
        content = [
            "import Foundation",
            "",
            "private final class BundleFinder {}",
            "",
            "extension Foundation.Bundle {",
            "    static let module: Bundle = {",
            "        let name = \"%s.bundle\"" % bundle_name,
            "        let candidates = [",
            "            Bundle.main.resourceURL,",
            "            Bundle(for: BundleFinder.self).resourceURL,",
            "            Bundle.main.bundleURL,",
            "        ]",
            "        for candidate in candidates {",
            "            if let url = candidate?.appendingPathComponent(name), let bundle = Bundle(url: url) {",
            "                return bundle",
            "            }",
            "        }",
            "        fatalError(\"unable to find bundle named \\(name)\")",
            "    }()",
            "}",
        ],
    )

def swift_package_library(name, package, srcs, deps = [], resources = [], module_name = None, testonly = False):
    """One target of a Swift package. resources: the files of its .process() resources."""
    module_name = module_name or name
    bundle_srcs = []
    data = []
    if resources:
        bundle_name = "%s_%s" % (package, module_name)
        apple_resource_bundle(
            name = name + "_resources",
            bundle_name = bundle_name,
            resources = resources,
            testonly = testonly,
        )
        _bundle_accessor(name = name + "_bundle_accessor", bundle_name = bundle_name)
        bundle_srcs = [":%s_bundle_accessor" % name]
        data = [":%s_resources" % name]
    swift_library(
        name = name,
        module_name = module_name,
        srcs = srcs + bundle_srcs,
        deps = deps,
        data = data,
        copts = SWIFT_COPTS,
        testonly = testonly,
        visibility = ["//visibility:public"],
    )

def swift_package_test(name, package, srcs, deps = [], resources = [], data = []):
    """A test target of a Swift package, run on the fastlane test simulator."""
    swift_package_library(
        name = name + "_lib",
        module_name = name,
        package = package,
        srcs = srcs,
        deps = deps,
        resources = resources,
        testonly = True,
    )
    ios_unit_test(
        name = name,
        bundle_name = name,
        minimum_os_version = MINIMUM_OS_VERSION,
        runner = "//ios:test_runner",
        deps = [":%s_lib" % name],
        data = data,
        env_inherit = ["SNAPSHOT_SOURCE_ROOT", "SNAPSHOT_ARTIFACTS"],
        visibility = ["//visibility:public"],
    )
