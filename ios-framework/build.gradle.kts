@file:OptIn(KotlinNativeCacheApi::class)

import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeCacheApi
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable
import java.nio.file.Files

plugins {
    alias(libs.plugins.app.kmp)
}

scaffold {
    useMetro()
    ignoreAll()
    useDependencyGuard("iosArm64CompileKlibraries")
    optIn("kotlin.experimental.ExperimentalObjCName")

    addIosTargetsWithXcFramework(
        frameworkName = "TvManiac",
    ) { framework ->
        with(framework) {
            isStatic = true
            if (debuggable) freeCompilerArgs += "-Xadd-light-debug=enable"
            if (!debuggable) freeCompilerArgs += "-Xbinary=smallBinary=true"
            freeCompilerArgs += listOf("-Xbinary=bundleId=Kotlin", "-Xexport-kdoc")

            export(projects.i18n.api)
            export(projects.i18n.generator)
            export(projects.core.appconfig.api)
            export(projects.core.logger.api)
            export(projects.core.featureFlags.api)
            export(projects.navigation.api)
            export(projects.domain.theme)
            export(projects.data.accountManager.api)
            export(projects.data.subscription.api)
            export(projects.features.calendar.presenter)
            export(projects.features.discover.nav)
            export(projects.features.discover.presenter)
            export(projects.features.home.nav)
            export(projects.features.home.presenter)
            export(projects.features.myShows.nav)
            export(projects.features.myShows.presenter)
            export(projects.features.continueWatching.presenter)
            export(projects.features.startWatching.presenter)
            export(projects.features.genreShows.presenter)
            export(projects.features.moreShows.presenter)
            export(projects.features.search.presenter)
            export(projects.features.seasonDetails.presenter)
            export(projects.features.settings.presenter)
            export(projects.features.statistics.presenter)
            export(projects.features.showDetails.nav)
            export(projects.features.showDetails.presenter)
            export(projects.features.showList.presenter)
            export(projects.features.trailers.presenter)
            export(projects.features.lists.presenter)
            export(projects.features.profile.presenter)
            export(projects.features.profile.nav)
            export(projects.features.progress.nav)
            export(projects.features.progress.presenter)
            export(projects.features.library.presenter)
            export(projects.features.upnext.presenter)
            export(projects.features.debug.presenter)
            export(projects.features.episodeSheet.presenter)
            export(projects.features.ratingSheet.presenter)
            export(projects.features.watchdateSelection.presenter)
            export(projects.features.featureFlags.presenter)
            export(projects.features.root.presenter)
            export(projects.core.deeplink.api)
            export(projects.features.root.nav)
            export(projects.core.testTags)

            export(libs.decompose.decompose)
            export(libs.essenty.lifecycle)
            export(libs.moko.resources)
        }
    }
}

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.withType<TestExecutable>().configureEach {
            linkerOpts("-U", "_FIRCLSExceptionRecordNSException", "-U", "_FIRCheckLinkDependencies")
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.appconfig.api)
                api(projects.core.appconfig.implementation)
                api(projects.core.util.api)
                api(projects.core.networkUtil.api)
                api(projects.core.networkUtil.implementation)
                api(projects.i18n.api)
                api(projects.i18n.generator)
                api(libs.moko.resources)
                api(projects.navigation.api)
                api(projects.data.accountManager.api)
                api(projects.data.subscription.api)
                api(projects.features.calendar.presenter)
                api(projects.features.discover.presenter)
                api(projects.features.myShows.presenter)
                api(projects.features.home.nav)
                api(projects.features.home.presenter)
                api(projects.features.genreShows.presenter)
                api(projects.features.moreShows.presenter)
                api(projects.features.search.presenter)
                api(projects.features.seasonDetails.presenter)
                api(projects.features.settings.presenter)
                api(projects.features.statistics.presenter)
                api(projects.features.showDetails.presenter)
                implementation(projects.features.showList.nav)
                api(projects.features.showList.presenter)
                api(projects.features.trailers.presenter)
                api(projects.features.lists.presenter)
                api(projects.features.profile.presenter)
                api(projects.features.progress.presenter)
                api(projects.features.myShows.presenter)
                api(projects.features.continueWatching.presenter)
                api(projects.features.startWatching.presenter)
                api(projects.features.library.presenter)
                api(projects.features.upnext.presenter)
                api(projects.features.debug.presenter)
                api(projects.features.episodeSheet.presenter)
                api(projects.features.ratingSheet.presenter)
                api(projects.features.watchdateSelection.presenter)
                implementation(projects.domain.featureFlags)
                implementation(projects.features.featureFlags.nav)
                api(projects.features.featureFlags.presenter)
                api(projects.features.root.presenter)
                implementation(projects.features.seasonDetails.nav)
                api(projects.features.showDetails.nav)
                api(projects.core.files.api)
                api(projects.domain.widget)
                api(projects.core.files.implementation)
                api(projects.core.deeplink.api)
                api(projects.core.deeplink.implementation)
                api(projects.features.root.nav)
                api(projects.features.discover.nav)
                api(projects.features.progress.nav)
                implementation(projects.features.library.nav)
                api(projects.features.profile.nav)
                api(projects.features.myShows.nav)
                api(projects.core.testTags)

                api(projects.domain.calendar)
                api(projects.domain.followedshows)
                api(projects.data.followedshows.api)
                api(projects.data.followedshows.implementation)
                api(projects.data.syncActivity.api)
                api(projects.data.syncActivity.implementation)
                api(projects.core.notifications.api)
                api(projects.core.notifications.implementation)
                implementation(projects.domain.notifications)
                implementation(projects.domain.telemetry)
                api(projects.domain.settings)

                api(projects.data.watchlistPrefs.api)
                api(projects.data.watchlistPrefs.implementation)
                api(projects.data.library.api)
                api(projects.data.library.implementation)
                api(projects.data.ratings.api)
                api(projects.data.ratings.implementation)
                api(projects.data.upnext.api)
                api(projects.data.upnext.implementation)
                api(projects.data.accountManager.implementation)
                api(projects.data.continueWatching.api)
                api(projects.data.continueWatching.implementation)
                api(projects.data.startWatching.api)
                api(projects.data.startWatching.implementation)
                api(projects.data.favorites.api)
                api(projects.data.favorites.implementation)
                api(projects.domain.continueWatching)
                api(projects.domain.startWatching)
                api(projects.domain.favorites)
                api(projects.domain.recentlyWatched)
                api(projects.data.calendar.api)
                api(projects.core.featureFlags.api)
                implementation(projects.data.calendar.implementation)
                implementation(projects.data.lists.api)
                implementation(projects.data.lists.implementation)
                implementation(projects.domain.lists)

                implementation(projects.api.simkl.implementation)
                implementation(projects.api.tmdb.api)
                implementation(projects.api.tmdb.implementation)
                implementation(projects.api.trakt.api)
                implementation(projects.api.trakt.implementation)
                implementation(projects.core.base)
                implementation(projects.core.locale.api)
                implementation(projects.core.locale.implementation)
                implementation(projects.core.logger.api)
                implementation(projects.core.logger.implementation)
                implementation(projects.core.featureFlags.implementation)
                implementation(projects.core.syncstate.api)
                implementation(projects.core.syncstate.implementation)
                implementation(projects.core.util.implementation)
                implementation(projects.core.tasks.api)
                implementation(projects.core.tasks.implementation)
                implementation(projects.core.connectivity.api)
                implementation(projects.core.connectivity.implementation)
                implementation(projects.data.cast.api)
                implementation(projects.data.cast.implementation)
                implementation(projects.data.genre.api)
                implementation(projects.data.genre.implementation)
                implementation(projects.data.episode.api)
                implementation(projects.data.episode.implementation)
                implementation(projects.data.featuredshows.api)
                implementation(projects.data.featuredshows.implementation)
                implementation(projects.data.watchlistPrefs.api)
                implementation(projects.data.watchlistPrefs.implementation)
                implementation(projects.data.popularshows.api)
                implementation(projects.data.popularshows.implementation)
                implementation(projects.data.recommendedshows.api)
                implementation(projects.data.recommendedshows.implementation)
                implementation(projects.data.requestManager.api)
                implementation(projects.data.requestManager.implementation)
                implementation(projects.data.seasondetails.api)
                implementation(projects.data.seasondetails.implementation)
                implementation(projects.data.search.api)
                implementation(projects.data.search.implementation)
                implementation(projects.data.seasons.api)
                implementation(projects.data.seasons.implementation)
                implementation(projects.data.showdetails.api)
                implementation(projects.data.showdetails.implementation)
                implementation(projects.data.shows.api)
                implementation(projects.data.shows.implementation)
                implementation(projects.data.similar.api)
                implementation(projects.data.similar.implementation)
                implementation(projects.data.topratedshows.api)
                implementation(projects.data.topratedshows.implementation)
                implementation(projects.data.trailers.api)
                implementation(projects.data.trailers.implementation)
                implementation(projects.data.trendingshows.api)
                implementation(projects.data.trendingshows.implementation)
                implementation(projects.data.upcomingshows.api)
                implementation(projects.data.upcomingshows.implementation)
                implementation(projects.data.watchStatus.api)
                implementation(projects.data.watchStatus.implementation)
                implementation(projects.data.watchproviders.api)
                implementation(projects.data.watchproviders.implementation)
                implementation(projects.domain.theme)
                implementation(projects.data.datastore.implementation)
                implementation(projects.data.subscription.implementation)
                implementation(projects.data.traktauth.implementation)
                implementation(projects.data.oauth.api)
                implementation(projects.data.oauth.implementation)
                implementation(projects.data.simklauth.implementation)
                implementation(projects.data.user.api)
                implementation(projects.data.user.implementation)
                implementation(projects.data.backup.implementation)
                implementation(projects.data.logout.implementation)
                implementation(projects.data.rewatch.implementation)
                implementation(projects.domain.user)
                implementation(projects.domain.followedshows)
                implementation(projects.domain.logout)
                implementation(projects.i18n.implementation)

                implementation(projects.navigation.implementation)
            }
        }

        commonTest.dependencies {
            implementation(libs.bundles.unittest)
        }

        iosTest.dependencies {
            implementation(projects.core.featureFlags.testing)
            implementation(projects.core.logger.testing)
        }
    }
}

tasks
    .matching { it.name.matches(Regex("symbolicLinkToAssemble.+AppleFrameworkForXcode.*Simulator.*")) }
    .configureEach {
        dependsOn(name.removePrefix("symbolicLinkTo").replaceFirstChar { it.lowercase() })
        outputs.upToDateWhen { false }
        val (configuration, target) =
            checkNotNull(
                Regex("symbolicLinkToAssemble(.+)AppleFrameworkForXcode(.+)").matchEntire(name),
            ) { "Preview link: unexpected task name $name" }.destructured
        val linkedFrameworkDir =
            layout.buildDirectory
                .dir("bin/${target.replaceFirstChar { it.lowercase() }}/${configuration.lowercase()}Framework")
                .get()
                .asFile
        doLast {
            val source = javaClass.getMethod("getFrameworkSymbolicLinkPath").invoke(this) as File
            check(Files.isSymbolicLink(source.toPath())) { "Preview link: expected a link at $source" }
            val builtProductsDir = checkNotNull(source.parentFile) { "Preview link: no products folder for $source" }
            val productsFolder = checkNotNull(builtProductsDir.parentFile) { "Preview link: no folder above $builtProductsDir" }
            val buildFolder = checkNotNull(productsFolder.parentFile) { "Preview link: no folder above $productsFolder" }
            val derivedDataRoot = checkNotNull(buildFolder.parentFile) { "Preview link: no folder above $buildFolder" }
            val configurationPlatform = builtProductsDir.name
            check(productsFolder.name == "Products") { "Preview link: expected a Products folder, got $productsFolder" }
            check(buildFolder.name == "Build") { "Preview link: expected a Build folder, got $buildFolder" }
            check('-' in configurationPlatform) { "Preview link: expected {Configuration}-{platform}, got $configurationPlatform" }
            val schemeName =
                if ('-' in derivedDataRoot.name) {
                    derivedDataRoot.name.substringBeforeLast('-')
                } else {
                    checkNotNull(System.getenv("SCHEME_NAME")) { "Preview link: no scheme name for ${derivedDataRoot.name}" }
                }
            val previewLink =
                buildFolder
                    .resolve("Intermediates.noindex")
                    .resolve("Previews")
                    .resolve(configurationPlatform.substringAfterLast('-'))
                    .resolve(schemeName)
                    .resolve("Products")
                    .resolve(configurationPlatform)
                    .resolve(source.name)
            previewLink.parentFile.mkdirs()
            Files.deleteIfExists(previewLink.toPath())
            Files.createSymbolicLink(previewLink.toPath(), source.toPath())
            val resourceBundles =
                checkNotNull(linkedFrameworkDir.listFiles { file -> file.extension == "bundle" }) {
                    "Preview link: no folder at $linkedFrameworkDir"
                }
            check(resourceBundles.isNotEmpty()) { "Preview link: no resource bundle in $linkedFrameworkDir" }
            resourceBundles.forEach {
                val previewBundle = previewLink.parentFile.resolve(it.name)
                previewBundle.deleteRecursively()
                it.copyRecursively(previewBundle)
            }
            logger.lifecycle("Preview link: $previewLink -> $source")
        }
    }
