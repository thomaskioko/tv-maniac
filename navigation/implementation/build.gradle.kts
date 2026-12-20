plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    useSerialization()

    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.coroutines.core)
            api(projects.core.base)
            implementation(projects.features.home.nav)
        }

        commonTest.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(projects.core.logger.testing)
            implementation(projects.features.discover.nav)
            implementation(projects.features.moreShows.nav)
            implementation(projects.features.seasonDetails.nav)
            implementation(projects.features.showDetails.nav)
            implementation(projects.features.myShows.nav)
            implementation(projects.navigation.implementation)
        }
    }
}
