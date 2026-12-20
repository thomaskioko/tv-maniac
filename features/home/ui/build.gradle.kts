plugins {
    alias(libs.plugins.app.ui)
}

dependencies {
    api(projects.core.base)
    api(projects.features.home.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.i18n.generator)
    implementation(projects.features.discover.nav)
    implementation(projects.features.profile.nav)
    implementation(projects.features.progress.nav)
    implementation(projects.features.myShows.nav)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.decompose.extensions.compose)

    api(libs.androidx.compose.ui.ui)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.decompose.decompose)
    implementation(libs.moko.resources)
}
