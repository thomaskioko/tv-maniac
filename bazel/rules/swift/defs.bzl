"""Forward existing BUILD labels to the pinned app rules."""

load(
    "@app_bazel_rules//bazel/rules/swift:defs.bzl",
    _MINIMUM_OS_VERSION = "MINIMUM_OS_VERSION",
    _SWIFT_COPTS = "SWIFT_COPTS",
    _TEST_ENV_INHERIT = "TEST_ENV_INHERIT",
    _TEST_TAG = "TEST_TAG",
    _swift_package_library = "swift_package_library",
    _swift_package_test = "swift_package_test",
    _swift_package_test_bundle = "swift_package_test_bundle",
)

MINIMUM_OS_VERSION = _MINIMUM_OS_VERSION
SWIFT_COPTS = _SWIFT_COPTS
TEST_ENV_INHERIT = _TEST_ENV_INHERIT
TEST_TAG = _TEST_TAG
swift_package_library = _swift_package_library
swift_package_test = _swift_package_test
swift_package_test_bundle = _swift_package_test_bundle
