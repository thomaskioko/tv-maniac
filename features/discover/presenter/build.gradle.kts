plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(projects.core.logger.api)
                api(projects.core.util.api)
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.domain.discover)
                api(projects.domain.episode)
                api(projects.domain.followedshows)
                api(projects.domain.genre)
                api(projects.domain.startWatching)
                api(projects.features.discover.nav)
                api(projects.features.episodeTracking.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                api(projects.domain.continueWatching)
                api(projects.data.datastore.api)
                implementation(projects.data.startWatching.api)
                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.episodeSheet.nav)
                implementation(projects.features.home.nav)
                implementation(projects.features.moreShows.nav)
                implementation(projects.features.progress.nav)
                implementation(projects.features.search.nav)
                implementation(projects.features.sectionBrowse.nav)
                implementation(projects.features.showDetails.nav)
                implementation(projects.features.seasonDetails.nav)
            }
        }

        androidMain {
            dependencies {
                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.featuredshows.api)
                implementation(projects.data.featuredshows.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.genre.api)
                implementation(projects.data.genre.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.popularshows.api)
                implementation(projects.data.popularshows.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.shows.api)
                implementation(projects.data.startWatching.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.data.topratedshows.api)
                implementation(projects.data.topratedshows.testing)
                implementation(projects.data.trendingshows.api)
                implementation(projects.data.trendingshows.testing)
                implementation(projects.data.upcomingshows.api)
                implementation(projects.data.upcomingshows.testing)
                implementation(projects.data.upnext.api)
                implementation(projects.data.upnext.testing)
                implementation(projects.features.episodeTracking.testing)
                implementation(projects.features.watchdateSelection.nav)
                implementation(projects.i18n.testing)
            }
        }
    }
}
