plugins {
    alias(libs.plugins.app.ui)
}

scaffold {
    optIn(
        "androidx.compose.foundation.ExperimentalFoundationApi",
        "androidx.compose.material3.ExperimentalMaterial3Api",
    )
}

dependencies {
    api(projects.core.base)
    api(projects.features.showDetails.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.features.episodeTracking.nav)
    implementation(projects.features.showDetails.nav)
    implementation(projects.core.view)
    implementation(projects.i18n.generator)

    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material.icons)

    testImplementation(projects.core.theme.api)

    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.coil.compose)
    testImplementation(libs.kotest.assertions)
}
