plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    optIn("kotlinx.coroutines.FlowPreview")
    useSerialization()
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
                api(projects.core.appconfig.api)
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
                api(projects.domain.whatsNew)
                api(projects.features.home.nav)
                api(projects.features.onboarding.nav)
                api(projects.features.root.nav)
                api(projects.i18n.api)

                api(libs.coroutines.core)

                implementation(projects.core.networkUtil.api)
                implementation(projects.core.theme.api)
                implementation(projects.features.debug.nav)
                implementation(projects.features.episodeDetails.nav)
                implementation(projects.features.seasonDetails.nav)
                implementation(projects.features.showDetails.nav)
                implementation(projects.features.whatsNew.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.deeplink.testing)
                implementation(projects.core.featureFlags.testing)
                implementation(projects.core.integration.infra)
                implementation(projects.core.logger.testing)
                implementation(projects.core.syncstate.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.logout.testing)
                implementation(projects.data.user.testing)
                implementation(projects.features.moreShows.nav)
                implementation(projects.features.ratingSheet.nav)
                implementation(projects.features.trailers.nav)
                implementation(projects.features.whatsNew.presenter)
                implementation(projects.i18n.testing)
                implementation(projects.navigation.testing)
            }
        }
    }
}
