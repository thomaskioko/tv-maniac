plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.androidx.paging.common)
                api(projects.data.accountManager.api)
            }
        }
    }
}
