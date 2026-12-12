"""The settings of the moko-resources generator, with the defaults of the Gradle multiplatformResources block."""

visibility("//...")

MOKO_VISIBILITIES = ["Public", "Internal"]

MOKO_BOOLEANS = ["true", "false"]

MOKO_DEFAULTS = {
    "class_name": "MR",
    "visibility": "Public",
    "strict_line_breaks": "false",
    "base_localization_region": "en",
    "resource_keys": "false",
}

MOKO_SETTING_KEYS = ["package_name", "bundle_id"] + MOKO_DEFAULTS.keys()

MOKO_RESOURCES_FOLDER = "src/commonMain/moko-resources"
