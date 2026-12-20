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
                implementation(libs.kotlin.serialization.core)
            }
        }
    }
}
