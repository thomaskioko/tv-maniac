plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.database.sqldelight)
                api(libs.coroutines.core)
            }
        }
    }
}
