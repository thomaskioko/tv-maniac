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
                api(projects.domain.showdetails)
                api(projects.features.castList.nav)
                api(projects.features.personSheet.nav)
                api(projects.i18n.api)

                api(libs.kotlinx.collections)

                implementation(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.cast.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
