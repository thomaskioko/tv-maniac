plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(projects.api.tmdb.api)
                api(projects.api.trakt.api)
                api(projects.core.base)
                api(projects.core.logger.api)
                api(projects.data.accountManager.api)
                api(projects.data.database.sqldelight)

                implementation(libs.sqldelight.extensions)
            }
        }

        androidMain {
            dependencies {
                implementation(projects.core.networkUtil.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.api.tmdb.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.data.database.testing)
            }
        }
    }
}
