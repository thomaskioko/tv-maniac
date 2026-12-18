plugins {
    alias(libs.plugins.app.domain)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.episode.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.episode.testing)
            }
        }
    }
}
