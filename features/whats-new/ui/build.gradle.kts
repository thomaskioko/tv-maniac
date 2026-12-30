plugins {
    alias(libs.plugins.app.ui)
}

scaffold {
    optIn(
        "androidx.compose.material3.ExperimentalMaterial3Api",
    )
}

dependencies {
    api(projects.core.base)
    api(projects.features.whatsNew.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.core.ktx)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)

    testImplementation(projects.core.theme.api)

    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.shadows.framework)
}
