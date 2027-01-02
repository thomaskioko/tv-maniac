plugins {
    alias(libs.plugins.app.presenter)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.util.api)
                api(projects.domain.upcomingEpisodes)
                api(projects.features.progress.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.util.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
