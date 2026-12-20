plugins {
    alias(libs.plugins.app.ui)
}

android {
    namespace = "com.thomaskioko.tvmaniac.android.feature.statistics"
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
    api(projects.features.statistics.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.core.view)
    implementation(projects.i18n.generator)

    implementation(libs.kotlinx.collections)
    implementation(libs.kotlinx.datetime)

    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.coroutines.core)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
