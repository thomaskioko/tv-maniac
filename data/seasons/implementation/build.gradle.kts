plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.base)
                api(projects.data.database.sqldelight)
                api(projects.data.datastore.api)

                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.database.testing)
            }
        }
    }
}
