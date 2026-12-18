plugins {
    alias(libs.plugins.app.kmp)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.navigation.api)
                api(projects.data.ratings.api)
                api(projects.domain.ratings)
            }
        }
    }
}
