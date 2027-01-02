plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.app.android)
}

scaffold {
    android {
        useCompose()
        useRoborazzi()
    }

    optIn("androidx.compose.material3.ExperimentalMaterial3Api")
}

android {
    defaultConfig {
        applicationId = "com.thomaskioko.tvmaniac.catalog"
    }
}

dependencies {
    implementation(projects.androidDesignsystem)
    implementation(projects.core.theme.api)
    implementation(projects.designTokens)
    implementation(projects.i18n.generator)

    implementation(libs.androidx.activity.base)
    implementation(libs.androidx.compose.activity)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.windowsize)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.ui.ui)
    implementation(libs.coil.base)
    implementation(libs.coil.coil)
    implementation(libs.coroutines.core)
    implementation(libs.moko.resources)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(projects.core.screenshotTests)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric.annotations)
}
