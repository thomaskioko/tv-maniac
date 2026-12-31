plugins {
    alias(libs.plugins.app.domain)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.logger.api)
                api(projects.core.syncstate.api)
                api(projects.core.util.api)
                api(projects.core.tasks.api)
                api(projects.data.accountManager.api)
                api(projects.data.cast.api)
                api(projects.data.database.sqldelight)
                api(projects.data.datastore.api)
                api(projects.data.episode.api)
                api(projects.data.library.api)
                api(projects.data.lists.api)
                api(projects.data.ratings.api)
                api(projects.data.rewatch.api)
                api(projects.data.user.api)
                api(projects.domain.rewatch)
                api(projects.i18n.api)

                implementation(projects.core.networkUtil.api)
                implementation(projects.core.view)
                implementation(libs.kotlinx.datetime)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.logger.testing)
                implementation(projects.core.syncstate.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.user.testing)
                implementation(projects.core.util.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
