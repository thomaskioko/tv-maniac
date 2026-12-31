plugins {
    alias(libs.plugins.app.implementation)
    alias(libs.plugins.app.buildconfig)
}

scaffold {
    addAndroidTarget()
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.api.tmdb.api)
            api(projects.api.trakt.api)
            implementation(projects.core.base)
        }
    }
}

buildConfig {
    packageName.set("com.thomaskioko.tvmaniac.appconfig")

    booleanField("IS_DEBUG", project.findProperty("app.debugOnly")?.toString()?.toBoolean() ?: false)

    stringField("TMDB_BASE_URL", "https://api.themoviedb.org/3")
    stringField("TRAKT_BASE_URL", "https://api.trakt.tv")
    stringFields.put(
        "WHATS_NEW",
        providers.fileContents(layout.settingsDirectory.file("build/release-notes/whats-new.txt")).asText.orElse(""),
    )
    stringFields.put(
        "CHANGE_LOG",
        providers.fileContents(layout.settingsDirectory.file("build/release-notes/change-log.txt")).asText.orElse(""),
    )

    buildConfigField("TMDB_ACCESS_TOKEN")
    buildConfigField("TRAKT_CLIENT_ID")
    buildConfigField("TRAKT_CLIENT_SECRET")
    buildConfigField("TRAKT_REDIRECT_URI")
    buildConfigField("SIMKL_CLIENT_ID")
    buildConfigField("SIMKL_CLIENT_SECRET")
    buildConfigField("SIMKL_REDIRECT_URI")
    buildConfigField("SENTRY_DSN_ANDROID")
    buildConfigField("SENTRY_DSN_IOS")
}
