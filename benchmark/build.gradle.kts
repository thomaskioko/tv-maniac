plugins {
    alias(libs.plugins.app.baseline.profile)
}

scaffold {
    benchmark {
        minSdkVersion(28)
        useManagedDevices()
    }
}

android {
    defaultConfig {
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.android.desugarJdkLibs)

    implementation(libs.androidx.junit)
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.benchmark.macro)
    implementation(libs.androidx.monitor)
    implementation(libs.androidx.uiautomator)
    implementation(projects.core.testTags)

    implementation(libs.junit4)
}
