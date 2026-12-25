plugins {
    alias(libs.plugins.app.presenter)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.genre.api)
                api(projects.features.genreShows.nav)

                api(libs.kotlinx.collections)

                api(projects.core.view)
                implementation(projects.data.showModel.api)
                implementation(projects.features.showDetails.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.genre.testing)
            }
        }
    }
}
