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
                api(projects.core.view)
                api(projects.core.logger.api)
                api(projects.data.accountManager.api)
                api(projects.data.subscription.api)
                api(projects.domain.calendar)
                api(projects.features.episodeTracking.nav)
                api(projects.features.progress.nav)
                api(projects.i18n.api)
                api(projects.i18n.generator)

                api(libs.kotlinx.collections)

                implementation(projects.data.calendar.api)
                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.features.episodeTracking.testing)
                implementation(libs.kotlinx.datetime)
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.calendar.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
