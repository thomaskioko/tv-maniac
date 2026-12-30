plugins {
    alias(libs.plugins.app.nav)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.serialization.json)
            }
        }
    }
}
