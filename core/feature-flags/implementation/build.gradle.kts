plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()

    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                api(libs.firebase.config)
                implementation(libs.okio)
                implementation(libs.coroutines.play.services)
            }
        }

        commonMain.dependencies {
            api(projects.core.appconfig.api)
            api(projects.core.base)
            api(projects.core.logger.api)

            api(libs.coroutines.core)
            api(libs.androidx.datastore.preference)
        }

        commonTest.dependencies {
            implementation(projects.core.featureFlags.testing)
            implementation(projects.core.logger.testing)
        }
    }
}
