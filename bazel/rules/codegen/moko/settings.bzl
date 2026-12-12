"""The settings of the moko-resources generator.

package_name is the multiplatformResources setting resourcesPackage, and every module sets it. class_name, visibility and
base_localization_region are the multiplatformResources settings resourcesClassName, resourcesVisibility and
iosBaseLocalizationRegion, with their defaults. strict_line_breaks is the Gradle
project property moko.resources.strictLineBreaks. bundle_id is the bundle identifier that the moko plugin derives, package_name.main.
resource_keys mirrors the generateMokoStrings task of the convention plugin of app-gradle-plugins: a module whose consumers read
its strings through StringResourceKey sets it to "true".
"""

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
