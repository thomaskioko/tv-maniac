plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.coroutines.core)
            api(projects.core.logger.api)
        }

        commonTest.dependencies {
            implementation(projects.core.logger.testing)
        }
    }
}
