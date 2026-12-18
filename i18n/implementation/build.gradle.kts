plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget(
        true,
        false,
        false,
        { },
        {
            baseline = file("lint-baseline.xml")
            disable += "AppBundleLocaleChanges"
        },
    )
}

kotlin {
    sourceSets {
        androidHostTest {
            dependencies {
                implementation(libs.androidx.test.core)
                implementation(projects.i18n.generator)
            }
        }

        androidMain {
            dependencies {
                api(projects.core.view)
                api(projects.i18n.generator)
            }
        }

        commonMain {
            dependencies {
                api(libs.coroutines.core)
                api(libs.moko.resources)
                api(projects.core.base)
                api(projects.core.locale.api)

                implementation(projects.core.networkUtil.api)
                implementation(projects.data.accountManager.api)
                implementation(projects.data.backup.api)
                implementation(projects.data.lists.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.i18n.testing)
            }
        }

        jvmTest {
            dependencies {
                implementation(projects.i18n.generator)
            }
        }
    }
}

dependencies {
    "androidHostTestCompilationImplementation"(libs.androidx.junit)
    "androidHostTestCompilationImplementation"(libs.robolectric)
}
