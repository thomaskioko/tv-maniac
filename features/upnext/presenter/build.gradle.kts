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
                api(projects.core.logger.api)
                api(projects.core.syncstate.api)
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.data.upnext.api)
                api(projects.domain.episode)
                api(projects.domain.followedshows)
                api(projects.domain.continueWatching)
                api(projects.features.episodeTracking.nav)
                api(projects.features.progress.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.seasonDetails.nav)
                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.features.episodeTracking.testing)
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.syncstate.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.continueWatching.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.requestManager.testing)
                implementation(projects.data.seasondetails.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.syncActivity.testing)
                implementation(projects.data.upnext.testing)
                implementation(projects.data.watchproviders.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.features.ratingSheet.nav)
                implementation(projects.features.watchdateSelection.nav)
                implementation(projects.i18n.testing)
            }
        }
    }
}
