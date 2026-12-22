package com.thomaskioko.tvmaniac.oauth.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import io.kotest.matchers.shouldBe
import net.openid.appauth.AuthorizationException.AuthorizationRequestErrors
import net.openid.appauth.AuthorizationException.GeneralErrors
import net.openid.appauth.AuthorizationException.TokenRequestErrors
import kotlin.test.Test

class AuthorizationErrorTest {

    @Test
    fun `should report a cancelled sign-in given the user closed the browser`() {
        GeneralErrors.USER_CANCELED_AUTH_FLOW.toAuthError() shouldBe AuthError.OAuthCancelled
    }

    @Test
    fun `should report a cancelled sign-in given the user refused access`() {
        AuthorizationRequestErrors.ACCESS_DENIED.toAuthError() shouldBe AuthError.OAuthCancelled
    }

    @Test
    fun `should report a failed sign-in given a token error`() {
        TokenRequestErrors.INVALID_GRANT.toAuthError() shouldBe AuthError.OAuthFailed
    }
}
