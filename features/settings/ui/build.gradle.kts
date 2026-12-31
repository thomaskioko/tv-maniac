plugins {
    alias(libs.plugins.app.ui)
}

android {
    namespace = "com.thomaskioko.tvmaniac.android.feature.settings"
}

scaffold {
    android {
        enableAndroidResources()
    }

    optIn(
        "androidx.compose.material3.ExperimentalMaterial3Api",
    )
}

dependencies {
    api(projects.core.base)
    api(projects.features.settings.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.annotation)
    implementation(projects.core.view)
    implementation(projects.core.theme.api)
    implementation(projects.i18n.generator)

    implementation(libs.androidx.browser)
    implementation(libs.androidx.compose.activity)
    implementation(libs.androidx.core.ktx)

    implementation(libs.androidx.activity.base)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)

    testImplementation(libs.kotest.assertions)
}
