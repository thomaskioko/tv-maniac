plugins {
    alias(libs.plugins.app.testing)
}

scaffold {
    useMetro()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.base)
                api(projects.core.logger.api)
                api(projects.core.view)
                api(projects.data.datastore.api)
                api(projects.data.episode.api)
                api(projects.data.followedshows.api)
                api(projects.data.library.api)
                api(projects.data.ratings.api)
                api(projects.data.subscription.api)
                api(projects.features.episodeTracking.nav)
                api(projects.i18n.api)
                api(projects.navigation.api)

                implementation(projects.domain.episode)
                implementation(projects.domain.followedshows)
                implementation(projects.domain.ratings)
                implementation(projects.features.episodeTracking.presenter)
            }
        }
    }
}
