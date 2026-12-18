plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.appconfig.api)
                api(projects.core.base)
                api(projects.data.accountManager.api)
                api(projects.data.oauth.api)
            }
        }
    }
}
