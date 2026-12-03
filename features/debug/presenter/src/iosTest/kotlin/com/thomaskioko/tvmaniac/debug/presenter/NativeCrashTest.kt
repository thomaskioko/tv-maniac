package com.thomaskioko.tvmaniac.debug.presenter

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class NativeCrashTest {

    @Test
    fun `should support native crashes given the app runs on iOS`() {
        NativeCrash().isSupported shouldBe true
    }
}
