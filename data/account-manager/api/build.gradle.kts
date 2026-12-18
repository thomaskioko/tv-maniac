plugins {
    alias(libs.plugins.app.api)
}

scaffold {
    useMetro()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.database.sqldelight)
            }
        }
    }
}
