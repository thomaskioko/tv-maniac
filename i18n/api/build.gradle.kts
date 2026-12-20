plugins {
    alias(libs.plugins.app.api)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.i18n.generator)
            }
        }

        iosTest {
            dependencies {
                implementation(libs.bundles.unittest)
            }
        }
    }
}
