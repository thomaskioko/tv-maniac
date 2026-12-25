plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.cast.api)
                api(projects.data.episode.api)
                api(projects.data.rewatch.api)
                api(projects.data.seasondetails.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.cast.testing)
                implementation(projects.data.seasondetails.testing)
            }
        }
    }
}
