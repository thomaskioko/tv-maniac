plugins {
    alias(libs.plugins.app.kmp)
}

scaffold {
    useMetro()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(libs.store5)
                api(projects.api.trakt.api)
                api(projects.core.base)
                api(projects.core.paging)
                api(projects.core.util.api)
                api(projects.core.logger.api)
                api(projects.core.syncstate.api)
                api(projects.data.accountManager.api)
                api(projects.data.backup.api)
                api(projects.data.database.sqldelight)
                api(projects.data.requestManager.api)
                api(projects.data.lists.api)
                api(projects.data.shows.api)
                api(projects.data.user.api)

                implementation(projects.core.networkUtil.api)
                implementation(projects.data.followedshows.api)
                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.bundles.unittest)
                implementation(projects.core.util.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.database.testing)
                implementation(projects.data.requestManager.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.syncstate.testing)
                implementation(projects.data.shows.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.user.testing)
            }
        }
    }
}
