plugins {
    alias(libs.plugins.app.testing)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.coroutines.core)
            api(libs.decompose.decompose)
            api(libs.turbine)
        }

        commonTest.dependencies {
            implementation(libs.bundles.unittest)
        }
    }
}
