plugins {
    alias(libs.plugins.app.ui)
}

dependencies {
    api(projects.core.base)
    api(projects.features.onboarding.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.core.view)
    implementation(projects.i18n.generator)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    implementation(libs.moko.resources.compose)

    testImplementation(projects.core.theme.api)
    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.shadows.framework)
}
