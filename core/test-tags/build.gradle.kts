plugins {
    alias(libs.plugins.app.kmp)
}

scaffold {
    addAndroidTarget()
    addIosTargetsWithXcFramework("TvManiacTestTags") { framework ->
        framework.isStatic = true
    }
}
