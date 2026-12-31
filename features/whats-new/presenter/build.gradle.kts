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
                api(projects.core.appconfig.api)
                api(projects.domain.whatsNew)
                api(projects.features.whatsNew.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.datastore.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
