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
                api(projects.core.view)
                api(projects.data.ratings.api)
                api(projects.domain.ratings)
                api(projects.features.ratingSheet.nav)
                api(projects.i18n.api)
                api(projects.i18n.generator)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.base.testing)
                implementation(projects.core.logger.testing)
                implementation(projects.data.episode.testing)
                implementation(projects.data.ratings.testing)
                implementation(projects.data.seasons.testing)
                implementation(projects.data.showdetails.testing)
                implementation(projects.i18n.testing)
            }
        }
    }
}
