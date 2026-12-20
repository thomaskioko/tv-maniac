plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()

    optIn(
        "kotlinx.coroutines.InternalCoroutinesApi",
    )
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.coroutines.core)
            implementation(libs.kotlinx.atomicfu)
        }
    }
}
