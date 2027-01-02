plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    optIn(
        "kotlinx.coroutines.ExperimentalCoroutinesApi",
        "kotlinx.coroutines.FlowPreview",
    )
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.logger.api)
                api(projects.core.util.api)
                api(projects.core.view)
                api(projects.domain.discover)
                api(projects.domain.genre)
                api(projects.features.sectionBrowse.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.data.shows.api)
                implementation(projects.domain.episode)
                implementation(projects.features.genreShows.nav)
                implementation(projects.features.moreShows.nav)
                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.genre.testing)
                implementation(projects.data.popularshows.testing)
                implementation(projects.data.topratedshows.testing)
                implementation(projects.data.trendingshows.testing)
                implementation(projects.data.upcomingshows.api)
                implementation(projects.data.upcomingshows.testing)
                implementation(projects.i18n.generator)
                implementation(projects.i18n.testing)
            }
        }
    }
}
