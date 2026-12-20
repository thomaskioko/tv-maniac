plugins {
    alias(libs.plugins.app.domain)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        androidMain.dependencies {
            implementation(libs.kotlinx.datetime)
        }

        commonMain.dependencies {
            api(libs.kotlinx.collections)
            api(projects.core.featureFlags.api)
        }

        commonTest.dependencies {
            implementation(projects.core.featureFlags.testing)
        }
    }
}
