plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.networkUtil.api)
                api(projects.data.accountManager.api)
                api(projects.data.database.sqldelight)
                api(libs.coroutines.core)

                implementation(libs.sqldelight.extensions)
            }
        }
    }
}
