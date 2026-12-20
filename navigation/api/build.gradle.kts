plugins {
    alias(libs.plugins.app.api)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.decompose.decompose)
            }
        }
    }
}
