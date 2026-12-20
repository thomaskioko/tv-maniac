plugins {
    alias(libs.plugins.app.testing)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.base)
            api(libs.coroutines.core)
        }
    }
}
