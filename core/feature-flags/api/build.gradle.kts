plugins {
    alias(libs.plugins.app.api)
}

scaffold {
    useMetro()
    useFeatureFlagCodegen()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.datetime)
            }
        }

        commonTest.dependencies {
            implementation(libs.bundles.unittest)
        }
    }
}
