plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    useSerialization()
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(projects.core.appconfig.api)
                api(projects.core.base)
                api(projects.core.logger.api)
                api(projects.core.syncstate.api)
                api(projects.core.util.api)
                api(projects.data.database.sqldelight)
                api(projects.data.datastore.api)
                api(projects.data.episode.api)

                api(libs.androidx.datastore.core)
                api(libs.androidx.datastore.preference)

                implementation(libs.kotlinx.serialization.json)
            }
        }

        androidMain {
            dependencies {
                implementation(libs.androidx.core.ktx)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.syncstate.testing)
                implementation(projects.core.util.testing)
                implementation(projects.data.followedshows.api)
                implementation(projects.data.backup.testing)
                implementation(projects.data.database.testing)
                implementation(projects.data.datastore.testing)
            }
        }
    }
}
