plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.appconfig.api)
            api(projects.core.base)
            api(projects.core.featureFlags.api)
            api(projects.core.launchArguments.api)
            api(projects.core.logger.api)

            implementation(libs.kotlinx.serialization.json)
        }

        commonTest.dependencies {
            implementation(libs.bundles.unittest)
            implementation(projects.core.featureFlags.testing)
        }
    }
}
