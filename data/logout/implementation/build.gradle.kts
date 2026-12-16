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
                api(projects.data.database.sqldelight)
                api(projects.data.logout.api)
                api(projects.data.ratings.api)
                api(projects.data.requestManager.api)
                api(projects.data.rewatch.api)
                api(projects.data.syncActivity.api)
                api(projects.data.user.api)
                api(projects.core.base)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.bundles.unittest)
                implementation(projects.data.database.testing)
                implementation(projects.data.followedshows.api)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.requestManager.testing)
                implementation(projects.data.rewatch.testing)
                implementation(projects.data.syncActivity.testing)
                implementation(projects.data.user.testing)
            }
        }
    }
}
