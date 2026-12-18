plugins {
    alias(libs.plugins.app.api)
}

scaffold {
    useMetro()
}

kotlin {
    sourceSets {
        commonTest {
            dependencies {
                implementation(libs.bundles.unittest)
            }
        }
    }
}
