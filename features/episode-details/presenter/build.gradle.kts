plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    useSerialization()

    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.logger.api)
                api(projects.core.util.api)
                api(projects.core.view)
                api(projects.data.cast.api)
                api(projects.data.datastore.api)
                api(projects.data.episode.api)
                api(projects.data.seasondetails.api)
                api(projects.data.seasons.api)
                api(projects.domain.episode)
                api(projects.domain.ratings)
                api(projects.domain.seasondetails)
                api(projects.features.episodeDetails.nav)
                api(projects.features.episodeTracking.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.features.personSheet.nav)
                implementation(projects.features.ratingSheet.nav)
                implementation(projects.features.seasonDetails.nav)
                implementation(projects.features.showDetails.nav)
                implementation(projects.features.watchdateSelection.nav)
                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.seasondetails.testing)
                implementation(projects.data.seasons.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.domain.rewatch)
                implementation(projects.features.episodeTracking.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
