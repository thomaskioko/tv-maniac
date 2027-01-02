buildscript {
    dependencies {
        constraints {
            classpath("com.autonomousapps:dependency-analysis-gradle-plugin") {
                version { strictly("3.17.0") }
                because("DAGP 3.18+ runs buildHealth out of memory, see autonomousapps/dependency-analysis-gradle-plugin#1878")
            }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.firebase.crashlytics.gradle) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.metro) apply false
    alias(libs.plugins.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform) apply false
    alias(libs.plugins.moko.resources) apply false
    alias(libs.plugins.serialization) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.app.root)
    alias(libs.plugins.app.android) apply false
    alias(libs.plugins.app.application) apply false
    alias(libs.plugins.app.baseline.profile) apply false
    alias(libs.plugins.app.design.tokens) apply false
    alias(libs.plugins.app.kmp) apply false
    alias(libs.plugins.app.nav) apply false
    alias(libs.plugins.app.presenter) apply false
    alias(libs.plugins.app.ui) apply false
    alias(libs.plugins.app.domain) apply false
    alias(libs.plugins.app.api) apply false
    alias(libs.plugins.app.implementation) apply false
    alias(libs.plugins.app.testing) apply false
    alias(libs.plugins.app.resource.generator) apply false
    alias(libs.plugins.app.spotless)
    alias(libs.plugins.app.metrics)
    alias(libs.plugins.app.buildconfig) apply false
}

metrics {
    ci {
        repository.set(providers.environmentVariable("GITHUB_REPOSITORY").orElse("thomaskioko/tv-maniac"))
        workflowGroups.put(
            "releases.json",
            listOf(
                "release-android.yml",
                "release-ios.yml",
                "beta-release.yml",
                "weekly-dev-build-android.yml",
                "weekly-dev-build-ios.yml",
            ),
        )
        workflowGroups.put("nightly.json", listOf("nightly.yml", "nightly-integration-tests.yml", "ios-binary-size.yml"))
        workflowGroups.put("baseline-profile-jobs.json", listOf("baseline-profile.yml"))
    }
    sections.put(
        "size.json",
        listOf(
            "size/ios-framework.json",
            "size/ios-modules.json",
            "size/android.json",
            "performance/r8.json",
            "size/ios-framework-bazel.json",
        ),
    )
    sections.put("bazel-build-data.json", listOf("build-data/bazel-build-ios.json"))
}
