plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.datetime)
                api(projects.core.networkUtil.api)
                api(projects.data.accountManager.api)
            }
        }
    }
}
