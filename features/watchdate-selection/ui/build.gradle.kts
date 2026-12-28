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
    api(projects.features.watchdateSelection.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.core.view)
    implementation(projects.i18n.generator)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.kotlinx.collections)
    implementation(libs.kotlinx.datetime)

    testImplementation(projects.core.theme.api)
    testImplementation(libs.kotlinx.datetime)

    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coroutines.core)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.kotest.assertions)
}
