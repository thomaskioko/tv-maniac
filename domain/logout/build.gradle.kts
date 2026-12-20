plugins {
    alias(libs.plugins.app.domain)
}

scaffold {
    optIn(
        "kotlinx.coroutines.ExperimentalCoroutinesApi",
    )
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.accountManager.api)
                api(projects.data.datastore.api)
                api(projects.data.logout.api)
                api(projects.data.user.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.logout.testing)
                implementation(projects.data.user.testing)
            }
        }
    }
}
