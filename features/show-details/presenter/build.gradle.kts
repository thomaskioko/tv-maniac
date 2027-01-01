plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    useSerialization()

    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(projects.i18n.generator)
            }
        }

        commonMain {
            dependencies {
                api(projects.core.logger.api)
                api(projects.core.notifications.api)
                api(projects.core.view)
                api(projects.core.util.api)
                api(projects.data.accountManager.api)
                api(projects.data.datastore.api)
                api(projects.data.episode.api)
                api(projects.data.rewatch.api)
                api(projects.data.seasondetails.api)
                api(projects.domain.episode)
                api(projects.domain.followedshows)
                api(projects.domain.notifications)
                api(projects.domain.ratings)
                api(projects.domain.rewatch)
                api(projects.domain.showdetails)
                api(projects.domain.similarshows)
                api(projects.domain.lists)
                api(projects.features.episodeTracking.nav)
                api(projects.features.ratingSheet.nav)
                api(projects.features.watchdateSelection.nav)
                api(projects.features.showDetails.nav)
                api(projects.features.showList.nav)
                implementation(projects.features.castList.nav)
                implementation(projects.features.personSheet.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                api(projects.features.root.nav)
                implementation(libs.kotlinx.datetime)
                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.seasonDetails.nav)
                implementation(projects.features.trailers.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.features.episodeTracking.testing)
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.notifications.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.recommendedshows.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.seasondetails.testing)
                implementation(projects.data.seasons.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.similar.testing)
                implementation(projects.data.trailers.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.upnext.testing)
                implementation(projects.data.watchproviders.testing)
                implementation(projects.i18n.testing)
                implementation(projects.data.subscription.testing)
            }
        }
    }
}
