plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()
    useSerialization()
}

kotlin {
    sourceSets {
        androidMain { dependencies { implementation(libs.ktor.okhttp) } }

        commonMain {
            dependencies {
                api(libs.ktor.core)
                api(projects.core.appconfig.api)
                api(projects.core.connectivity.api)
                api(projects.core.logger.api)
                api(projects.core.networkUtil.api)
                implementation(projects.core.base)
                implementation(libs.ktor.logging)
                implementation(libs.ktor.negotiation)
                implementation(libs.ktor.serialization.json)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.ktor.mock)
                implementation(libs.ktor.serialization)
                implementation(projects.core.connectivity.testing)
                implementation(projects.core.integration.stubs)
                implementation(projects.core.logger.testing)
            }
        }

        iosMain {
            dependencies {
                implementation(libs.ktor.darwin)
                implementation(projects.core.integration.stubs)
            }
        }
    }
}
