plugins {
    alias(libs.plugins.app.ui)
}

scaffold {
    optIn(
        "androidx.compose.foundation.ExperimentalFoundationApi",
    )
}

dependencies {
    api(projects.core.base)
    api(projects.features.startWatching.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.features.home.nav)
    implementation(projects.core.view)
    implementation(projects.i18n.generator)

    implementation(libs.kotlinx.collections)

    implementation(libs.coroutines.core)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
