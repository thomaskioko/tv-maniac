plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    optIn("kotlinx.coroutines.FlowPreview")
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
                api(projects.core.connectivity.api)
                api(projects.core.logger.api)
                api(projects.core.syncstate.api)
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.data.datastore.api)
                api(projects.core.deeplink.api)
                api(projects.domain.episode)
                api(projects.domain.logout)
                api(projects.domain.user)
                api(projects.features.home.nav)
                api(projects.features.root.nav)
                api(projects.i18n.api)

                api(libs.coroutines.core)

                implementation(projects.core.networkUtil.api)
                implementation(projects.core.theme.api)
                implementation(projects.features.debug.nav)
                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.seasonDetails.nav)
                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.integration.infra)
                implementation(projects.features.moreShows.nav)
                implementation(projects.features.ratingSheet.nav)
                implementation(projects.features.trailers.nav)
                implementation(projects.i18n.testing)
            }
        }
    }
}
