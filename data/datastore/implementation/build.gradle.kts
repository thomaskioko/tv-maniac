plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()

    optIn(
        "kotlinx.coroutines.ExperimentalCoroutinesApi",
        "kotlinx.coroutines.InternalCoroutinesApi",
    )
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(libs.okio)
            }
        }

        commonMain {
            dependencies {
                api(projects.core.locale.api)
                api(projects.core.logger.api)
                api(projects.core.imageloading.api)
                implementation(projects.core.base)

                api(libs.androidx.datastore.preference)
            }
        }

        commonTest { dependencies { implementation(libs.bundles.unittest) } }
    }
}
