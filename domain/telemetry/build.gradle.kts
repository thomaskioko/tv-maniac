plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.connectivity.api)
                api(projects.core.logger.api)
                api(projects.data.accountManager.api)
                api(projects.data.subscription.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.connectivity.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.subscription.testing)
            }
        }
    }
}
