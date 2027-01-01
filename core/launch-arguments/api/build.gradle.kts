plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.core)
        }
    }
}
