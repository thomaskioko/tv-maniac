plugins {
    alias(libs.plugins.app.implementation)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(projects.core.base)
                api(projects.data.oauth.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.oauth.testing)
            }
        }
    }
}
