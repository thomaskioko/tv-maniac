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
    api(projects.features.profile.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.annotation)
    implementation(projects.features.home.nav)
    implementation(projects.core.view)
    implementation(projects.i18n.generator)

    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
