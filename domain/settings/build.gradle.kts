plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(libs.kotlinx.datetime)
            }
        }

        commonMain {
            dependencies {
                api(projects.core.util.api)
                api(projects.data.datastore.api)
                api(projects.data.subscription.api)
                api(projects.core.theme.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.datastore.testing)
            }
        }
    }
}
