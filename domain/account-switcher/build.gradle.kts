plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.logger.api)
                api(projects.data.accountManager.api)
                api(projects.data.episode.api)
                api(projects.data.library.api)
                api(projects.data.logout.api)
                api(projects.data.lists.api)
                api(projects.data.rewatch.api)
                api(projects.domain.continueWatching)
                api(projects.domain.library)
                api(projects.domain.user)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.library.testing)
                implementation(projects.data.logout.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.rewatch.testing)
            }
        }
    }
}
