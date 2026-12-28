plugins {
    alias(libs.plugins.app.kmp)
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                api(projects.data.showModel.api)
            }
        }

        commonMain {
            dependencies {
                api(projects.data.featuredshows.api)
                api(libs.coroutines.core)
            }
        }
    }
}
