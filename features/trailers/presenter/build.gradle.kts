plugins {
    alias(libs.plugins.app.presenter)
}

scaffold {
    optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.logger.api)
                api(projects.core.view)
                api(projects.domain.showdetails)
                api(projects.features.trailers.nav)
                api(projects.i18n.api)

                implementation(projects.i18n.generator)

                api(libs.kotlinx.collections)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.logger.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.data.trailers.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
