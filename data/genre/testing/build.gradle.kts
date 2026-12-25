plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.shows.model)
                api(libs.coroutines.core)
            }
        }
    }
}
