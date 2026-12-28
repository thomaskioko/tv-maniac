plugins {
    alias(libs.plugins.app.kmp)
    alias(libs.plugins.sqldelight)
}

scaffold {
    addAndroidTarget()
    useMetro()
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(libs.androidx.sqlite.framework)
                implementation(libs.sqldelight.driver.android)
                implementation(libs.sqlite.android)
            }
        }

        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(projects.core.logger.api)

                implementation(libs.sqldelight.extensions)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotest.assertions)
                implementation(libs.kotlin.test)
            }
        }

        iosMain { dependencies { implementation(libs.sqldelight.driver.native) } }

        jvmTest {
            dependencies {
                implementation(projects.core.logger.testing)
                implementation(projects.data.database.sqldelight)
                implementation(libs.sqldelight.driver.jvm)
                implementation(libs.sqldelight.jdbc.driver)
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    systemProperty(
        "tvmaniac.sqldelight.schemas.dir",
        layout.projectDirectory.dir("src/commonMain/sqldelight/com/thomaskioko/tvmaniac/schemas").asFile.absolutePath,
    )
}

sqldelight {
    databases {
        create("TvManiacDatabase") {
            packageName = "com.thomaskioko.tvmaniac.db"
            dialect(libs.sqldelight.dialect)

            schemaOutputDirectory.set(file("src/commonMain/sqldelight/com/thomaskioko/tvmaniac/schemas"))
            migrationOutputDirectory.set(file("src/commonMain/sqldelight/com/thomaskioko/tvmaniac/migrations"))
            verifyMigrations = true
        }
    }
}
