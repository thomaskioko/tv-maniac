plugins {
    alias(libs.plugins.app.ui)
}

scaffold {
    android {
        libraryConfiguration {
            lint {
                baseline = file("lint-baseline.xml")
                disable += "UsingMaterialAndMaterial3Libraries"
            }
        }
    }

    optIn(
        "androidx.compose.foundation.ExperimentalFoundationApi",
        "androidx.compose.material.ExperimentalMaterialApi",
        "androidx.compose.material3.ExperimentalMaterial3Api",
    )
}

dependencies {
    api(projects.core.base)
    api(projects.features.discover.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.features.episodeTracking.nav)
    implementation(projects.features.home.nav)
    implementation(projects.core.view)
    implementation(projects.i18n.generator)
    implementation(libs.androidx.compose.material)

    testImplementation(projects.core.theme.api)
    testImplementation(libs.kotest.assertions)

    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
