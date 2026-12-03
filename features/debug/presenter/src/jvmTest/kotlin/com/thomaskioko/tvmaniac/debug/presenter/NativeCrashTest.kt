package com.thomaskioko.tvmaniac.debug.presenter

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class NativeCrashTest {

    @Test
    fun `should not support native crashes given the app runs on the JVM`() {
        NativeCrash().isSupported shouldBe false
    }
}
