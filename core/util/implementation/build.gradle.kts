plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget(false, true)

    optIn(
        "kotlinx.coroutines.ExperimentalCoroutinesApi",
        "kotlin.time.ExperimentalTime",
    )
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.coroutines.core)
            api(libs.kotlinx.datetime)
            implementation(libs.kermit)
        }

        androidMain.dependencies {
            implementation(libs.kermit.core)
        }

        commonTest.dependencies {
            implementation(projects.core.util.testing)
        }

        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.kotlin.test.junit)
            }
        }
    }
}

dependencies {
    "androidHostTestCompilationImplementation"(libs.androidx.junit)
    "androidHostTestCompilationImplementation"(libs.robolectric)
}
