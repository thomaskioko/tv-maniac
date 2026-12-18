plugins {
    alias(libs.plugins.app.domain)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
    optIn("kotlinx.coroutines.FlowPreview")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.followedshows.api)
                api(projects.data.library.api)
            }
        }
    }
}
