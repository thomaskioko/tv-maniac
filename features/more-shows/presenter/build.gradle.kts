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
                api(projects.core.logger.api)
                api(projects.core.util.api)
                api(projects.data.popularshows.api)
                api(projects.data.startWatching.api)
                api(projects.data.topratedshows.api)
                api(projects.data.trendingshows.api)
                api(projects.data.upcomingshows.api)
                api(projects.domain.startWatching)
                api(projects.features.moreShows.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.popularshows.testing)
                implementation(projects.data.seasondetails.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.startWatching.testing)
                implementation(projects.data.topratedshows.testing)
                implementation(projects.data.trendingshows.testing)
                implementation(projects.data.upcomingshows.testing)
                implementation(projects.data.watchproviders.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
