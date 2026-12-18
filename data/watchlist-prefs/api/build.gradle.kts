plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.datastore.api)
            }
        }
    }
}
