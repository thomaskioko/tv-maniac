plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.people.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.people.testing)
            }
        }
    }
}
