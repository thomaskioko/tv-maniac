plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.accountManager.api)
                api(projects.data.database.sqldelight)
                api(projects.data.shows.model)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.database.testing)

                implementation(libs.kotest.assertions)
                implementation(libs.kotlin.test)
            }
        }
    }
}
