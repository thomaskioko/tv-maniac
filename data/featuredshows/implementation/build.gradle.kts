plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                api(projects.data.shows.api)
                implementation(projects.core.networkUtil.api)
            }
        }

        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(libs.store5)
                api(projects.api.tmdb.api)
                api(projects.api.trakt.api)
                api(projects.core.base)
                api(projects.core.util.api)
                api(projects.data.database.sqldelight)
                api(projects.data.requestManager.api)

                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.api.tmdb.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.database.testing)
                implementation(projects.data.requestManager.testing)
                implementation(projects.data.shows.testing)
            }
        }
    }
}
