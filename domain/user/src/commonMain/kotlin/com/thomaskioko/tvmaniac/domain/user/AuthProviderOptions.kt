package com.thomaskioko.tvmaniac.domain.user

import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer

public fun authProviderOptions(localizer: Localizer, simklEnabled: Boolean): List<AuthProviderOption> =
    buildList {
        add(SyncProviderSource.TRAKT)
        if (simklEnabled) add(SyncProviderSource.SIMKL)
    }.map { provider ->
        AuthProviderOption(
            provider = provider,
            label = localizer.getString(StringResourceKey.LabelAuthContinueWith, provider.displayName),
        )
    }
