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
                api(libs.androidx.work.runtime)
            }
        }

        commonMain {
            dependencies {
                api(projects.core.logger.api)
                implementation(libs.coroutines.core)
            }
        }

        iosMain {
            dependencies {
                api(projects.core.connectivity.api)
                implementation(projects.core.base)
            }
        }

        iosTest {
            dependencies {
                implementation(projects.core.connectivity.testing)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.logger.testing)
            }
        }

        androidHostTest {
            dependencies {
                implementation(libs.coroutines.test)
                implementation(libs.kotest.assertions)
                implementation(libs.androidx.test.core)
                implementation(libs.androidx.work.testing)
                implementation(projects.core.logger.testing)
            }
        }
    }
}

dependencies {
    "androidHostTestCompilationImplementation"(libs.androidx.junit)
    "androidHostTestCompilationImplementation"(libs.robolectric)
}
