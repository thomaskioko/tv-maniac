package com.thomaskioko.tvmaniac.appconfig

public data class AppMetadata(
    val versionName: String,
    val versionCode: Int,
    val packageName: String,
    val platform: Platform,
    val buildType: String = versionName.substringAfter(delimiter = '-', missingDelimiterValue = "release"),
)

public enum class Platform {
    ANDROID,
    IOS,
}
