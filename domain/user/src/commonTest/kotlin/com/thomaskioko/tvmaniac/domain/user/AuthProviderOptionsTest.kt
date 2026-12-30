package com.thomaskioko.tvmaniac.domain.user

import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class AuthProviderOptionsTest : BaseLocalizerTest() {

    private val trakt = AuthProviderOption(provider = SyncProviderSource.TRAKT, label = "Continue with Trakt")
    private val simkl = AuthProviderOption(provider = SyncProviderSource.SIMKL, label = "Continue with Simkl")

    @Test
    fun `should offer Trakt then Simkl given a signed-out person`() {
        authProviderOptions(FakeLocalizer()) shouldBe listOf(trakt, simkl)
    }
}
