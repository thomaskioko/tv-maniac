plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.networkUtil.api)
                api(projects.data.accountManager.api)
                api(libs.coroutines.core)
            }
        }
    }
}
