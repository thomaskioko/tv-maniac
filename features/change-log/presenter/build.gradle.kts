plugins {
    alias(libs.plugins.app.presenter)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.util.api)
                api(projects.domain.whatsNew)
                api(projects.features.changeLog.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlinx.datetime)
                implementation(projects.core.appconfig.api)
                implementation(projects.core.util.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
