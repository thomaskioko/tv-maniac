plugins {
    alias(libs.plugins.app.presenter)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.features.progress.nav)

                api(libs.coroutines.core)

                implementation(projects.features.home.nav)
            }
        }
    }
}
