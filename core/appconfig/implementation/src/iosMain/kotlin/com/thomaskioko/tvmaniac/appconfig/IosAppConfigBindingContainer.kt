package com.thomaskioko.tvmaniac.appconfig

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import platform.Foundation.NSBundle
import platform.Foundation.NSProcessInfo

private const val WHATS_NEW_ENV = "TVMANIAC_WHATS_NEW"
private const val CHANGE_LOG_ENV = "TVMANIAC_CHANGE_LOG"

@BindingContainer
@ContributesTo(AppScope::class)
public object IosAppConfigBindingContainer {

    @Provides
    public fun provideAppMetadata(): AppMetadata {
        val bundle = NSBundle.mainBundle
        val versionName = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
        val versionCode = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String
        val buildType = bundle.objectForInfoDictionaryKey("BuildType") as? String

        return AppMetadata(
            versionName = versionName ?: "Unknown",
            versionCode = versionCode?.toIntOrNull() ?: 0,
            packageName = bundle.bundleIdentifier ?: "Unknown",
            platform = Platform.IOS,
            buildType = buildType ?: "release",
        )
    }

    @Provides
    @WhatsNewTextOverride
    public fun provideWhatsNewTextOverride(): String? =
        NSProcessInfo.processInfo.environment[WHATS_NEW_ENV] as String?

    @Provides
    @ChangeLogTextOverride
    public fun provideChangeLogTextOverride(): String? =
        NSProcessInfo.processInfo.environment[CHANGE_LOG_ENV] as String?
}
