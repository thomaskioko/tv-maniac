plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.datetime)
                api(projects.core.util.api)
                api(projects.data.episode.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.util.testing)
                implementation(projects.data.episode.testing)
            }
        }
    }
}
