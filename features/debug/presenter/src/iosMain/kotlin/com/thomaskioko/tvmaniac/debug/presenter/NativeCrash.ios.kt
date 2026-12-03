package com.thomaskioko.tvmaniac.debug.presenter

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.pointed
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.value

internal actual val isNativeCrashSupported: Boolean = true

@OptIn(ExperimentalForeignApi::class)
internal actual fun triggerNativeCrash() {
    1L.toCPointer<ByteVar>()!!.pointed.value = 1
}
