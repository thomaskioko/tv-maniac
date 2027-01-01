plugins {
    alias(libs.plugins.app.domain)
}

scaffold {
    optIn("kotlinx.coroutines.FlowPreview")
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.util.api)
                api(projects.data.cast.api)
                api(projects.data.episode.api)
                api(projects.data.followedshows.api)
                api(projects.data.library.api)
                api(projects.data.recommendedshows.api)
                api(projects.data.seasondetails.api)
                api(projects.data.seasons.api)
                api(projects.data.showdetails.api)
                api(projects.data.similar.api)
                api(projects.data.trailers.api)
                api(projects.data.watchproviders.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.util.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.followedshows.testing)
                implementation(projects.data.recommendedshows.testing)
                implementation(projects.data.seasondetails.testing)
                implementation(projects.data.seasons.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.similar.testing)
                implementation(projects.data.trailers.testing)
                implementation(projects.data.watchproviders.testing)
            }
        }
    }
}
