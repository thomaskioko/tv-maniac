plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                api(libs.firebase.crashlytics)
                implementation(libs.kermit.core)
                implementation(libs.sentry.android.core)
            }
        }

        commonMain.dependencies {
            api(projects.core.appconfig.api)
            api(projects.core.base)
            api(projects.core.featureFlags.api)
            implementation(libs.kermit)
            implementation(libs.kotlinx.atomicfu)
        }

        iosMain.dependencies {
            implementation(libs.crashkios.crashlytics)
        }

        commonTest.dependencies {
            implementation(projects.core.featureFlags.testing)
            implementation(projects.core.logger.testing)
        }
    }
}
