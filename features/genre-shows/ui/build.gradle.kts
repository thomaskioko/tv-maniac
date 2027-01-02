plugins {
    alias(libs.plugins.app.ui)
}

scaffold {
    optIn(
        "androidx.compose.foundation.ExperimentalFoundationApi",
        "androidx.compose.material.ExperimentalMaterialApi",
        "androidx.compose.material3.ExperimentalMaterial3Api",
    )
}

dependencies {
    api(projects.core.base)
    api(projects.features.genreShows.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.i18n.generator)
    implementation(libs.androidx.compose.material)
    implementation(libs.androidx.paging.compose)

    implementation(libs.androidx.paging.common)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    testImplementation(projects.core.theme.api)
    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.kotest.assertions)
}
