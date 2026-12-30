package com.thomaskioko.tvmaniac.domain.user

import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class AuthErrorMessageTest : BaseLocalizerTest() {

    private val localizer = FakeLocalizer()

    @Test
    fun `should show the login failed message given the sign-in fails`() {
        message(AuthError.OAuthFailed) shouldBe localizer.getString(StringResourceKey.ErrorLoginFailed)
    }

    @Test
    fun `should show the login failed message given the token exchange fails`() {
        message(AuthError.TokenExchangeFailed) shouldBe localizer.getString(StringResourceKey.ErrorLoginFailed)
    }

    @Test
    fun `should show no message given the user cancels the sign-in`() {
        message(AuthError.OAuthCancelled) shouldBe null
    }

    @Test
    fun `should show the authentication message given the token is expired`() {
        message(AuthError.TokenExpired) shouldBe localizer.getString(StringResourceKey.ErrorAuthFailed)
    }

    @Test
    fun `should show the network message given the network fails`() {
        message(AuthError.NetworkError) shouldBe localizer.getString(StringResourceKey.ErrorNetwork)
    }

    @Test
    fun `should show the browser message given no browser is available`() {
        message(AuthError.NoBrowserAvailable) shouldBe localizer.getString(StringResourceKey.ErrorLoginNoBrowser)
    }

    @Test
    fun `should show the generic message given the error is unknown`() {
        message(AuthError.Unknown) shouldBe localizer.getString(StringResourceKey.ErrorGeneric)
    }

    private fun message(error: AuthError): String? = error.toUiMessage(localizer)?.message
}
