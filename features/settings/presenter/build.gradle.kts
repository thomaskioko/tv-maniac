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
                api(projects.data.backup.api)
                api(projects.core.featureFlags.api)
                api(projects.core.logger.api)
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.data.datastore.api)
                api(projects.data.rewatch.api)
                api(projects.data.subscription.api)
                api(projects.data.user.api)
                api(projects.domain.accountSwitcher)
                api(projects.domain.backup)
                api(projects.domain.logout)
                api(projects.domain.rewatch)
                api(projects.domain.notifications)
                api(projects.domain.settings)
                api(projects.domain.whatsNew)
                implementation(projects.domain.user)
                api(projects.core.theme.api)
                api(projects.core.appconfig.api)
                api(projects.features.settings.nav)
                api(projects.i18n.api)
                api(projects.i18n.generator)

                api(libs.kotlinx.collections)

                implementation(projects.features.changeLog.nav)
                implementation(projects.features.debug.nav)
                implementation(projects.features.whatsNew.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.tasks.testing)
                implementation(projects.core.base.testing)
                implementation(projects.data.backup.testing)
                implementation(projects.core.featureFlags.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.logout.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.user.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
