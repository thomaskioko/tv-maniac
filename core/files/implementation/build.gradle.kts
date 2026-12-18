plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlinx.serialization.json)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.files.testing)
            }
        }
    }
}
