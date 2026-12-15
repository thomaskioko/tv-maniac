plugins {
    alias(libs.plugins.app.kmp)
}

scaffold {
    addAndroidTarget()
    addIosTargetsWithXcFramework("TvManiacTestTags") { framework ->
        framework.isStatic = true
    }
}

apply(from = isolated.rootProject.projectDirectory.file("gradle/xcode-preview-link.gradle.kts"))
