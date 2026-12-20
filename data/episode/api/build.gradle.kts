plugins {
    alias(libs.plugins.app.api)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.data.accountManager.api)
                api(projects.data.database.sqldelight)
                api(projects.data.upnext.api)
                api(projects.data.followedshows.api)
            }
        }
    }
}
