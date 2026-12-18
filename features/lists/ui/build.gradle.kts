plugins {
    alias(libs.plugins.app.ui)
}

android {
    namespace = "com.thomaskioko.tvmaniac.android.feature.lists"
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
    api(projects.features.lists.presenter)
    api(projects.navigation.api)
    api(projects.navigation.ui)

    api(libs.androidx.compose.foundation)
    implementation(projects.i18n.generator)

    implementation(libs.androidx.paging.compose)

    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.paging.common)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.collections)
    implementation(libs.moko.resources)
    testImplementation(libs.androidx.activity.base)
}
