plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.appconfig.api)
                api(projects.data.datastore.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.datastore.testing)
            }
        }
    }
}
