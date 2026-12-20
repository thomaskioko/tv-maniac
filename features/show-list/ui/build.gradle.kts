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
    api(projects.features.showList.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    implementation(projects.core.view)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.kotlinx.collections)

    testImplementation(projects.core.theme.api)

    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coroutines.core)
    testImplementation(libs.androidx.activity.base)
    testImplementation(libs.kotest.assertions)
}
