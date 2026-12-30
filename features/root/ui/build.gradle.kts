plugins {
    alias(libs.plugins.app.ui)
}

scaffold {
    optIn(
        "androidx.compose.material3.ExperimentalMaterial3Api",
    )
}

dependencies {
    api(projects.navigation.ui)
    api(projects.features.root.presenter)

    implementation(projects.navigation.api)
    implementation(projects.features.home.nav)
    implementation(projects.features.onboarding.nav)
    implementation(projects.features.root.nav)
    implementation(projects.core.base)
    implementation(projects.i18n.generator)

    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.compose.activity)

    implementation(libs.androidx.activity.base)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coroutines.core)
    implementation(libs.decompose.decompose)
    implementation(libs.moko.resources)
    implementation(libs.moko.resources.compose)
}
