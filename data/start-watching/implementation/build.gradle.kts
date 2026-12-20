plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(libs.store5)
                api(projects.api.tmdb.api)
                api(projects.core.base)
                api(projects.core.networkUtil.api)
                api(projects.core.util.api)
                api(projects.data.accountManager.api)
                api(projects.data.database.sqldelight)
                api(projects.data.followedshows.api)
                api(projects.data.requestManager.api)
                api(projects.data.shows.api)

                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.api.tmdb.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.database.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.requestManager.testing)
                implementation(projects.data.shows.testing)
                implementation(projects.data.startWatching.testing)
            }
        }
    }
}
