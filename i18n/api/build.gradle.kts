plugins {
    alias(libs.plugins.app.kmp)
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
