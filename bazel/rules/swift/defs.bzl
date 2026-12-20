"""Macros for the Swift packages of ios/Packages, as SwiftPM builds them in a Debug build."""

load("@bazel_skylib//rules:write_file.bzl", "write_file")
load("@rules_apple//apple:ios.bzl", "ios_unit_test")
load("@rules_apple//apple:resources.bzl", "apple_resource_bundle")
load("@rules_swift//swift:swift_library.bzl", "swift_library")

visibility("//...")

MINIMUM_OS_VERSION = "26.0"
SWIFT_COPTS = ["-DDEBUG", "-swift-version", "5"]
TEST_ENV_INHERIT = ["SNAPSHOT_SOURCE_ROOT", "SNAPSHOT_ARTIFACTS", "SNAPSHOT_TESTING_RECORD"]
TEST_TAG = "swift_package_test"

def _bundle_accessor(name):
    return [
        "import Foundation",
        "",
        "private final class BundleFinder {}",
        "",
        "extension Foundation.Bundle {",
        "    static let module: Bundle = {",
        "        let name = \"%s.bundle\"" % name,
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
    ]

def _swift_package_library_impl(name, visibility, package, module_name, srcs, deps, resources, testonly, tags):
    module_name = module_name or name
    accessor_srcs = []
    data = []
    if resources:
        resource_bundle = "%s_%s" % (package, module_name)
        apple_resource_bundle(
            name = name + "_resources",
            bundle_name = resource_bundle,
            resources = resources,
            testonly = testonly,
            tags = tags,
            visibility = visibility,
        )
        write_file(
            name = name + "_bundle_accessor",
            out = name + "_bundle_accessor.swift",
            content = _bundle_accessor(resource_bundle),
            testonly = testonly,
            tags = tags,
            visibility = visibility,
        )
        accessor_srcs = [":" + name + "_bundle_accessor"]
        data = [":" + name + "_resources"]
    swift_library(
        name = name,
        module_name = module_name,
        srcs = srcs + accessor_srcs,
        deps = deps,
        data = data,
        copts = SWIFT_COPTS,
        testonly = testonly,
        tags = tags,
        visibility = visibility,
    )

swift_package_library = macro(
    doc = """A target of a Swift package, as SwiftPM builds it in a Debug build.

    Creates `name`, a swift_library with the module name of `module_name`. With `resources` it also creates `name`_resources,
    an apple_resource_bundle named `package`_`module_name`, and `name`_bundle_accessor, the Bundle.module accessor that SwiftPM generates,
    which the library compiles.
    """,
    implementation = _swift_package_library_impl,
    attrs = {
        "package": attr.string(mandatory = True, configurable = False, doc = "The name of the Swift package."),
        "module_name": attr.string(configurable = False, doc = "The name of the Swift module. Defaults to `name`."),
        "srcs": attr.label_list(mandatory = True, allow_files = [".swift"], configurable = False, doc = "The Swift sources, such as glob([\"Sources/Foo/**/*.swift\"]). The macro cannot call glob()."),
        "deps": attr.label_list(configurable = False, doc = "The other targets, remote packages and frameworks that the sources import."),
        "resources": attr.label_list(allow_files = True, configurable = False, doc = "The files of the .process() resources of the target."),
        "testonly": attr.bool(configurable = False, doc = "Whether only tests can depend on the library."),
        "tags": attr.string_list(configurable = False, doc = "The tags of every target of the macro."),
    },
)

def _swift_package_test_impl(name, visibility, package, srcs, deps, resources, data, runner, tags):
    swift_package_library(
        name = name + "_lib",
        module_name = name,
        package = package,
        srcs = srcs,
        deps = deps,
        resources = resources,
        testonly = True,
        tags = tags + [TEST_TAG],
        visibility = visibility,
    )
    native.filegroup(
        name = name + "_data",
        srcs = data,
        testonly = True,
        tags = tags + [TEST_TAG],
        visibility = visibility,
    )
    ios_unit_test(
        name = name,
        bundle_name = name,
        minimum_os_version = MINIMUM_OS_VERSION,
        runner = runner,
        deps = [":" + name + "_lib"],
        data = data,
        env_inherit = TEST_ENV_INHERIT,
        tags = tags + [TEST_TAG],
        visibility = visibility,
    )

swift_package_test = macro(
    doc = """A test target of a Swift package, run on the simulator of `runner` with no test host.

    Creates `name`_lib, the testonly swift_package_library of the sources with the module name `name`, `name`_data, a filegroup
    of `data` for swift_package_test_bundle, and `name`, an ios_unit_test of the library and `data`. Both have the tag swift_package_test, so that --build_tag_filters=-swift_package_test leaves the tests out. The test inherits the snapshot environment variables:
    SNAPSHOT_TESTING_RECORD and SNAPSHOT_ARTIFACTS, read by swift-snapshot-testing, and SNAPSHOT_SOURCE_ROOT, read by SnapshotTestingLib.
    """,
    implementation = _swift_package_test_impl,
    attrs = {
        "package": attr.string(mandatory = True, configurable = False, doc = "The name of the Swift package."),
        "srcs": attr.label_list(mandatory = True, allow_files = [".swift"], configurable = False, doc = "The Swift sources of the test target. The macro cannot call glob()."),
        "deps": attr.label_list(configurable = False, doc = "The targets that the test imports."),
        "resources": attr.label_list(allow_files = True, configurable = False, doc = "The files of the .process() resources of the test target."),
        "data": attr.label_list(allow_files = True, configurable = False, doc = "The files that the test reads at run time, such as the reference images of a snapshot test."),
        "runner": attr.label(default = Label("//ios:test_runner"), configurable = False, doc = "The ios_xctestrun_runner that runs the test."),
        "tags": attr.string_list(configurable = False, doc = "The tags of every target of the macro. The test library and the test also get swift_package_test."),
    },
)

def _swift_package_test_bundle_impl(name, visibility, tests, runner, tags):
    ios_unit_test(
        name = name,
        bundle_name = name,
        minimum_os_version = MINIMUM_OS_VERSION,
        runner = runner,
        deps = [test.same_package_label(test.name + "_lib") for test in tests],
        data = [test.same_package_label(test.name + "_data") for test in tests],
        env_inherit = TEST_ENV_INHERIT,
        tags = tags + [TEST_TAG, "manual"],
        visibility = visibility,
    )

swift_package_test_bundle = macro(
    doc = """One test bundle that holds the test targets of several Swift packages, run on the simulator of `runner` with no test host.

    Creates `name`, an ios_unit_test that links the `name`_lib library and the `name`_data files of each swift_package_test in `tests`.
    Each library keeps its module name, so XCTest names a test by its package, such as CalendarTests.CalendarScreenTest. The bundle links
    the static frameworks once, where one bundle for each package links them once for each. It has the tags swift_package_test and
    manual, so that a wildcard such as //... leaves it out and the tests do not run twice.
    """,
    implementation = _swift_package_test_bundle_impl,
    attrs = {
        "tests": attr.label_list(mandatory = True, configurable = False, doc = "The swift_package_test targets whose tests the bundle holds."),
        "runner": attr.label(default = Label("//ios:test_runner"), configurable = False, doc = "The ios_xctestrun_runner that runs the test."),
        "tags": attr.string_list(configurable = False, doc = "The tags of the bundle. It also gets swift_package_test and manual."),
    },
)
