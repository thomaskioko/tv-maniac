plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.appconfig.api)
                api(projects.data.datastore.api)

                api(libs.kotlinx.datetime)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.datastore.testing)
            }
        }
    }
}
