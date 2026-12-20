plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.accountManager.api)
                api(projects.core.util.api)
                api(projects.data.rewatch.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.rewatch.testing)
            }
        }
    }
}
