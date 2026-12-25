plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.showModel.api)
                api(libs.coroutines.core)
            }
        }
    }
}
