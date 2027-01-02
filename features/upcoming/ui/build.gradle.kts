plugins {
    alias(libs.plugins.app.ui)
}

dependencies {
    api(projects.core.base)
    api(projects.features.upcoming.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.features.home.nav)
    implementation(projects.i18n.generator)
    implementation(libs.kotlinx.collections)

    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.moko.resources)
    testImplementation(projects.core.theme.api)
    testImplementation(libs.androidx.activity.base)
}
