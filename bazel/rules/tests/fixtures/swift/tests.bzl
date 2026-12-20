"""Analysis tests of swift_package_library, swift_package_test and swift_package_test_bundle over the Swift fixtures."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "subjects")

visibility("//...")

_PACKAGE = "bazel/rules/tests/fixtures/swift"

def _labels(env, target, attribute):
    return env.expect.that_target(target).attr(
        attribute,
        factory = lambda value, *, meta: subjects.collection([dep.label for dep in value], meta = meta),
    )

def _resource_bundle_impl(env, target):
    env.expect.that_target(target).attr("bundle_name", factory = lambda value, *, meta: subjects.str(value, meta = meta)).equals("Fixture_Resourced")
    _labels(env, target, "resources").contains(Label("//%s:Sources/Resourced/Resources/data.json" % _PACKAGE))

def _test_resource_bundle(name):
    analysis_test(name = name, target = ":Resourced_resources", impl = _resource_bundle_impl)

def _bundle_accessor_impl(env, target):
    accessor = env.expect.that_target(target).action_generating(_PACKAGE + "/Resourced_bundle_accessor.swift").content()
    accessor.contains("extension Foundation.Bundle {")
    accessor.contains("static let module: Bundle")
    accessor.contains("Fixture_Resourced.bundle")

def _test_bundle_accessor(name):
    analysis_test(name = name, target = ":Resourced_bundle_accessor", impl = _bundle_accessor_impl)

def _library_with_resources_impl(env, target):
    _labels(env, target, "data").contains(Label("//%s:Resourced_resources" % _PACKAGE))
    _labels(env, target, "srcs").contains(Label("//%s:Resourced_bundle_accessor" % _PACKAGE))

def _test_library_with_resources(name):
    analysis_test(name = name, target = ":Resourced", impl = _library_with_resources_impl)

def _test_data_impl(env, target):
    _labels(env, target, "data").contains(Label("//%s:Tests/ImageTests/__Snapshots__/ImageTests/one.1.png" % _PACKAGE))
    env.expect.that_target(target).attr("env_inherit", factory = lambda value, *, meta: subjects.collection(value, meta = meta)).contains_exactly([
        "SNAPSHOT_SOURCE_ROOT",
        "SNAPSHOT_ARTIFACTS",
        "SNAPSHOT_TESTING_RECORD",
    ])

def _test_data(name):
    analysis_test(name = name, target = ":ImageTests", impl = _test_data_impl)

def _framework_impl(env, target):
    _labels(env, target, "deps").contains(Label("//ios:TvManiac"))

def _test_framework(name):
    analysis_test(name = name, target = ":Framed", impl = _framework_impl)

def _tags_impl(env, target):
    env.expect.that_target(target).tags().contains("swift_package_test")

def _test_tags_of_the_test_library(name):
    analysis_test(name = name, target = ":ImageTests_lib", impl = _tags_impl)

def _test_tags_of_the_test(name):
    analysis_test(name = name, target = ":ImageTests", impl = _tags_impl)

def _bundle_libraries_impl(env, target):
    _labels(env, target, "deps").contains_exactly([
        Label("//%s:ImageTests_lib" % _PACKAGE),
        Label("//%s:FramedTests_lib" % _PACKAGE),
    ])

def _test_bundle_libraries(name):
    analysis_test(name = name, target = ":AllTests.__internal__.__test_bundle", impl = _bundle_libraries_impl)

def _bundle_reference_images_impl(env, target):
    _labels(env, target, "data").contains_at_least([
        Label("//%s:ImageTests_data" % _PACKAGE),
        Label("//%s:FramedTests_data" % _PACKAGE),
    ])

def _test_bundle_reference_images(name):
    analysis_test(name = name, target = ":AllTests", impl = _bundle_reference_images_impl)

def _bundle_data_impl(env, target):
    env.expect.that_target(target).default_outputs().contains("%s/Tests/ImageTests/__Snapshots__/ImageTests/one.1.png" % _PACKAGE)

def _test_bundle_data(name):
    analysis_test(name = name, target = ":ImageTests_data", impl = _bundle_data_impl)

def _bundle_tags_impl(env, target):
    env.expect.that_target(target).tags().contains_at_least(["swift_package_test", "manual"])

def _test_tags_of_the_bundle(name):
    analysis_test(name = name, target = ":AllTests", impl = _bundle_tags_impl)

def swift_test_suite(name):
    test_suite(name = name, tests = [
        _test_resource_bundle,
        _test_bundle_accessor,
        _test_library_with_resources,
        _test_data,
        _test_framework,
        _test_tags_of_the_test_library,
        _test_tags_of_the_test,
        _test_bundle_libraries,
        _test_bundle_reference_images,
        _test_bundle_data,
        _test_tags_of_the_bundle,
    ])
