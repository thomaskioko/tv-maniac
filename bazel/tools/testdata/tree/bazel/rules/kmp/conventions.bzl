"""The conventions of the fixture tree."""

visibility("//...")

TARGETS = ["ios_simulator_arm64", "ios_arm64"]

FRAGMENTS = ["commonMain", "nativeMain", "appleMain", "iosMain"]
REFINES = ["nativeMain:commonMain", "appleMain:nativeMain", "iosMain:appleMain"]

KOTLIN_VERSION = "2.5.0"
LANGUAGE_VERSION = "2.5"

BASE_KOTLINC_OPTS = [
    "-g",
    "-enable-assertions",
    "-language-version",
    "2.5",
    "-progressive",
    "-Xexplicit-api=strict",
    "-Xexpect-actual-classes",
]

BASE_OPT_INS = [
    "kotlin.time.ExperimentalTime",
    "kotlin.uuid.ExperimentalUuidApi",
]
