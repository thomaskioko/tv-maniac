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
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.data.lists.api)
                api(projects.data.user.api)
                api(projects.i18n.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.user.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
