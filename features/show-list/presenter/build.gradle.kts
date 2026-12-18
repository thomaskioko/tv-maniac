plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    useSerialization()
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        androidMain.dependencies {
            implementation(projects.data.lists.api)
        }

        commonMain {
            dependencies {
                api(projects.core.featureFlags.api)
                api(projects.core.logger.api)
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.domain.lists)
                api(projects.features.showList.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.featureFlags.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.lists.testing)
                implementation(projects.data.user.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
