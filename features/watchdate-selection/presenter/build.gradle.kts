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
                api(projects.data.episode.api)
                api(projects.domain.episode)
                api(projects.domain.ratings)
                api(projects.domain.rewatch)
                api(projects.domain.showdetails)
                api(projects.features.ratingSheet.nav)
                api(projects.features.watchdateSelection.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
