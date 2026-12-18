plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.util.api)
                api(projects.data.database.sqldelight)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.util.testing)
                implementation(projects.data.database.testing)
            }
        }
    }
}
