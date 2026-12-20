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
    api(projects.features.progress.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.features.home.nav)
    implementation(projects.features.progress.nav)
    implementation(projects.i18n.generator)
    implementation(libs.androidx.compose.foundation)

    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
