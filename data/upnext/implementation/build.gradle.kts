plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    optIn("kotlinx.coroutines.DelicateCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(projects.data.datastore.api)
                api(projects.data.episode.api)

                implementation(projects.core.base)
            }
        }
    }
}
