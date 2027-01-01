plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(projects.core.networkUtil.api)
            }
        }

        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(libs.store5)
                api(projects.api.tmdb.api)
                api(projects.core.base)
                api(projects.core.locale.api)
                api(projects.core.util.api)
                api(projects.data.database.sqldelight)
                api(projects.data.requestManager.api)

                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.api.tmdb.testing)
                implementation(projects.core.locale.testing)
                implementation(projects.core.networkUtil.api)
                implementation(projects.core.util.testing)
                implementation(projects.data.database.testing)
                implementation(projects.data.requestManager.testing)
                implementation(libs.kotlinx.serialization.json)
            }
        }
    }
}
