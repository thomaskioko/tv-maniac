plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.showdetails.api)
                api(projects.data.similar.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.similar.testing)
            }
        }
    }
}
