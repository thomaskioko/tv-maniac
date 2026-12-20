plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget(false, true)
}

kotlin {
    sourceSets {
        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.androidx.junit)
                implementation(libs.androidx.test.core)
                implementation(libs.bundles.unittest)
                implementation(libs.kotlin.test.junit)
                runtimeOnly(libs.androidx.runner)
            }
        }

        commonMain {
            dependencies {
                api(libs.coroutines.core)
                implementation(projects.core.base)
            }
        }
    }
}
