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
    api(projects.features.myShows.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.features.home.nav)
    implementation(projects.features.myShows.nav)
    implementation(projects.i18n.generator)

    implementation(libs.androidx.compose.activity)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.kotlinx.collections)

    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
