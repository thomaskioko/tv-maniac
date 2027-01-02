plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    optIn("androidx.paging.ExperimentalPagingApi", "kotlin.time.ExperimentalTime")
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
                api(projects.core.logger.api)
                api(projects.core.paging)
                api(projects.core.util.api)
                api(projects.data.database.sqldelight)
                api(projects.data.requestManager.api)

                implementation(libs.kotlinx.datetime)
                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.api.tmdb.testing)
                implementation(projects.api.trakt.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.networkUtil.api)
                implementation(projects.core.util.testing)
                implementation(projects.data.database.testing)
                implementation(projects.data.requestManager.testing)
                implementation(projects.data.shows.api)
                implementation(projects.data.shows.testing)
            }
        }
    }
}
