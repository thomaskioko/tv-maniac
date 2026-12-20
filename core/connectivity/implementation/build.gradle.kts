plugins {
    alias(libs.plugins.app.implementation)
}

scaffold {
    addAndroidTarget()
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.base)
        }
    }
}
