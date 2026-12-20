plugins {
    alias(libs.plugins.app.kmp)
    alias(libs.plugins.app.resource.generator)
    alias(libs.plugins.moko.resources)
}

scaffold {
    addAndroidTarget(
        true,
        false,
        false,
        { },
        {
            baseline = file("lint-baseline.xml")
            disable += "UnusedResources"
        },
    )

    addIosTargetsWithXcFramework("i18n") { framework ->
        with(framework) {
            isStatic = true

            export(libs.moko.resources)
        }
    }
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                api(libs.moko.resources.compose)
            }
        }

        commonMain {
            dependencies {
                api(libs.moko.resources)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.i18n.testing)

                implementation(libs.bundles.unittest)
            }
        }
    }
}

multiplatformResources {
    resourcesPackage.set("com.thomaskioko.tvmaniac.i18n")
}

resourceGenerator {
    swiftKeysFile.set(
        isolated.rootProject.projectDirectory.file("ios/Packages/TvManiacKit/Sources/TvManiacKit/Extensions/StringKeys.swift"),
    )
}
