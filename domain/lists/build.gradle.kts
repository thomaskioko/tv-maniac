plugins {
    alias(libs.plugins.app.domain)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.accountManager.api)
                api(projects.data.lists.api)
                api(projects.data.showdetails.api)
                api(projects.data.user.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.user.testing)
            }
        }
    }
}
