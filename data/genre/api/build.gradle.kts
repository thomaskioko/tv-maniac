plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.showModel.api)
                api(libs.androidx.paging.common)
            }
        }
    }
}
