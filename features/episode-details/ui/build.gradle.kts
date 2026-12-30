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
    api(projects.features.episodeDetails.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.core.view)
    implementation(projects.i18n.generator)

    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.activity)
    implementation(libs.androidx.compose.material3.windowsize)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coil.base)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)

    testImplementation(projects.core.theme.api)
    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.androidx.core.ktx)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.coil.compose)
    testImplementation(libs.differ)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.okio)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.core)
    testImplementation(libs.shadows.framework)
}
