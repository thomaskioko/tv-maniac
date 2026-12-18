plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    useSerialization()

    optIn(
        "kotlinx.coroutines.ExperimentalCoroutinesApi",
    )
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.domain.user)
                api(projects.features.home.nav)

                implementation(projects.features.discover.nav)
                implementation(projects.features.profile.nav)
                implementation(projects.features.progress.nav)
                implementation(projects.features.myShows.nav)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.integration.infra)
            }
        }
    }
}
