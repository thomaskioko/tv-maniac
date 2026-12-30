plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.featureFlags.api)
                api(projects.core.theme.api)
                api(projects.core.view)
                api(projects.data.accountManager.api)
                api(projects.data.datastore.api)
                api(projects.data.subscription.api)
                api(projects.features.onboarding.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.domain.user)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.featureFlags.testing)
                implementation(projects.data.accountManager.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.data.subscription.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
