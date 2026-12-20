plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.syncActivity.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.syncActivity.testing)
            }
        }
    }
}
