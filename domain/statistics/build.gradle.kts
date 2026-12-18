plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.datetime)
                api(projects.core.util.api)
                api(projects.data.database.sqldelight)
                api(projects.data.episode.api)
                api(projects.data.ratings.api)
                api(projects.data.rewatch.api)
                api(projects.data.watchStatus.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.util.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.rewatch.testing)
            }
        }
    }
}
