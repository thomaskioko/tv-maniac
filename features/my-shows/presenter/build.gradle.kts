plugins {
    alias(libs.plugins.app.presenter)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.subscription.api)
                api(projects.data.watchlistPrefs.api)
                api(projects.features.myShows.nav)
                api(projects.i18n.api)

                api(libs.coroutines.core)

                implementation(projects.features.home.nav)
            }
        }

        androidMain {
            dependencies {
                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.subscription.testing)
                implementation(projects.data.watchlistPrefs.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
