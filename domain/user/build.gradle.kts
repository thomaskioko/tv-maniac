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
                api(projects.data.lists.api)
                api(projects.data.user.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.user.testing)
            }
        }
    }
}
