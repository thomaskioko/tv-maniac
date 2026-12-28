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
                api(projects.data.trendingshows.api)
                api(libs.coroutines.core)
            }
        }
    }
}
