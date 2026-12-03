import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable

plugins {
    alias(libs.plugins.app.kmp)
}

scaffold {
    addAndroidTarget()
    useMetro()
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.appconfig.api)
            api(projects.core.base)
            api(projects.core.featureFlags.api)
            api(projects.core.logger.api)
            implementation(libs.kotlinx.atomicfu)
            implementation("io.sentry:sentry-kotlin-multiplatform:${libs.versions.sentry.kotlin.multiplatform.get()}") {
                exclude(group = "io.sentry", module = "sentry-android-ndk")
            }
        }

        commonTest.dependencies {
            implementation(libs.bundles.unittest)
            implementation(projects.core.featureFlags.testing)
            implementation(projects.core.logger.testing)
        }
    }
}

apply(from = isolated.rootProject.projectDirectory.file("gradle/sentry-cocoa-test-link.gradle.kts"))

@Suppress("UNCHECKED_CAST")
val sentryCocoaLinkerOpts = extra["sentryCocoaLinkerOpts"] as Provider<List<String>>

kotlin {
    targets.withType<KotlinNativeTarget>().matching { it.name == "iosSimulatorArm64" || it.name == "iosX64" }.configureEach {
        binaries.withType<TestExecutable>().configureEach {
            linkerOpts(sentryCocoaLinkerOpts.get())
            linkTaskProvider.configure { dependsOn("fetchSentryCocoa") }
        }
    }
}
