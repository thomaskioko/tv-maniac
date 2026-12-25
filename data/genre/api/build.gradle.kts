plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.shows.model)
                api(libs.androidx.paging.common)
            }
        }
    }
}
