plugins {
    alias(libs.plugins.app.ui)
}

dependencies {
    api(projects.core.base)
    api(projects.features.trailers.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.constraintlayout)
    implementation(libs.youtubePlayer)

    api(libs.androidx.compose.ui.ui)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
}
