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
                api(projects.core.view)
                api(projects.data.followedshows.api)
                api(projects.data.seasondetails.api)
                api(projects.domain.episode)
                api(projects.domain.ratings)
                api(projects.domain.seasondetails)
                api(projects.features.episodeTracking.nav)
                api(projects.features.ratingSheet.nav)
                api(projects.features.watchdateSelection.nav)
                api(projects.features.seasonDetails.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.personSheet.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.features.episodeTracking.testing)
                implementation(libs.kotlinx.datetime)
                implementation(projects.core.logger.testing)
                implementation(projects.core.base.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.seasondetails.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
