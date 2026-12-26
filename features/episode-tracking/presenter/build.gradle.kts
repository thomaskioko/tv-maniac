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
                api(projects.core.view)
                api(projects.domain.episode)
                api(projects.domain.ratings)
                api(projects.features.episodeTracking.nav)

                api(libs.kotlinx.collections)

                implementation(projects.features.ratingSheet.nav)
                implementation(projects.features.watchdateSelection.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.logger.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.subscription.testing)
            }
        }
    }
}
