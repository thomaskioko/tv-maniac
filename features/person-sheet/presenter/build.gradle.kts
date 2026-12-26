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
                api(projects.core.logger.api)
                api(projects.core.util.api)
                api(projects.core.view)
                api(projects.domain.people)
                api(projects.features.personSheet.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.features.showDetails.nav)
                implementation(projects.i18n.generator)
                implementation(libs.kotlinx.datetime)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.people.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
