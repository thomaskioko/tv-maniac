plugins {
    alias(libs.plugins.app.presenter)
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(projects.data.shows.api)
            }
        }

        commonMain {
            dependencies {
                api(projects.data.popularshows.api)
                api(projects.data.startWatching.api)
                api(projects.data.topratedshows.api)
                api(projects.data.trendingshows.api)
                api(projects.data.upcomingshows.api)
                api(projects.features.moreShows.nav)

                api(libs.kotlinx.collections)

                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.popularshows.testing)
                implementation(projects.data.startWatching.testing)
                implementation(projects.data.topratedshows.testing)
                implementation(projects.data.trendingshows.testing)
                implementation(projects.data.upcomingshows.testing)
            }
        }
    }
}
