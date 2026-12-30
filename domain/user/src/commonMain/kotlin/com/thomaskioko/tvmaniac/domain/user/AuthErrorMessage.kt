package com.thomaskioko.tvmaniac.domain.user

import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer

public fun AuthError.toUiMessage(localizer: Localizer): UiMessage? = when (this) {
    AuthError.OAuthFailed, AuthError.TokenExchangeFailed -> UiMessage(localizer.getString(StringResourceKey.ErrorLoginFailed))
    AuthError.OAuthCancelled -> null
    AuthError.TokenExpired -> UiMessage(localizer.getString(StringResourceKey.ErrorAuthFailed))
    AuthError.NetworkError -> UiMessage(localizer.getString(StringResourceKey.ErrorNetwork))
    AuthError.NoBrowserAvailable -> UiMessage(localizer.getString(StringResourceKey.ErrorLoginNoBrowser))
    AuthError.Unknown -> UiMessage(localizer.getString(StringResourceKey.ErrorGeneric))
}
