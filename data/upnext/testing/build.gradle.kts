plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
            }
        }
    }
}
