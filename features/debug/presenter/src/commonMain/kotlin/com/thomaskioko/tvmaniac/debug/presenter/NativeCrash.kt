package com.thomaskioko.tvmaniac.debug.presenter

internal expect val isNativeCrashSupported: Boolean

internal expect fun triggerNativeCrash()

internal class NativeCrash(
    val isSupported: Boolean = isNativeCrashSupported,
    val trigger: () -> Unit = ::triggerNativeCrash,
)
