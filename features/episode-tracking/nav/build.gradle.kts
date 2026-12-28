plugins {
    alias(libs.plugins.app.nav)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.view)

                api(libs.coroutines.core)
                api(libs.kotlinx.collections)
            }
        }
    }
}
