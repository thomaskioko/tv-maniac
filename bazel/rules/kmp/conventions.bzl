"""What every Kotlin module shares, as the app.kmp convention plugin of app-gradle-plugins sets it.

Each assignment is a literal, so that the generator can read it with Python ast.literal_eval.
"""

visibility("//...")

# The Kotlin/Native targets of each module: the simulator, and the device.
TARGETS = ["ios_simulator_arm64", "ios_arm64"]

# The source sets of an iOS compile. kmp_klib adds the leaf source set of the target itself.
FRAGMENTS = ["commonMain", "nativeMain", "appleMain", "iosMain"]
REFINES = ["nativeMain:commonMain", "appleMain:nativeMain", "iosMain:appleMain"]

# The generator check compares these with the Kotlin Gradle plugin and the rules_kmp patch.
KOTLIN_VERSION = "2.5.0"
LANGUAGE_VERSION = "2.5"

# BasePlugin sets the first five through compilerOptions, and the rest as free arguments, with
# the return value checker outside tests. KotlinMultiplatformPlugin adds the iOS ones.
BASE_KOTLINC_OPTS = [
    "-g",
    "-enable-assertions",
    "-language-version",
    "2.5",
    "-progressive",
    "-Xconsistent-data-class-copy-visibility",
    "-Xcontext-sensitive-resolution",
    "-Xexpect-actual-classes",
    "-Xreturn-value-checker=check",
    "-Xallocator=custom",
    "-Xadd-light-debug=enable",
]

# The opt-ins of every module, without the -opt-in= prefix.
BASE_OPT_INS = [
    "kotlin.time.ExperimentalTime",
    "kotlin.uuid.ExperimentalUuidApi",
    "kotlinx.cinterop.ExperimentalForeignApi",
    "kotlinx.cinterop.BetaInteropApi",
]
