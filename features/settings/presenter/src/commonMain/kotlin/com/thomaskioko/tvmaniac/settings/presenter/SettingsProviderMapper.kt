package com.thomaskioko.tvmaniac.settings.presenter

import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsAuthProvider
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsSyncProvider

internal fun AuthProviderOption.toSettingsAuthProvider(): SettingsAuthProvider = SettingsAuthProvider(
    provider = provider.toSettingsSyncProvider(),
    label = label,
)

internal fun SyncProviderSource.toSettingsSyncProvider(): SettingsSyncProvider = when (this) {
    SyncProviderSource.TRAKT -> SettingsSyncProvider.TRAKT
    SyncProviderSource.SIMKL -> SettingsSyncProvider.SIMKL
}

internal fun SettingsSyncProvider.toSyncProviderSource(): SyncProviderSource = when (this) {
    SettingsSyncProvider.TRAKT -> SyncProviderSource.TRAKT
    SettingsSyncProvider.SIMKL -> SyncProviderSource.SIMKL
}

internal val SettingsSyncProvider.displayName: String
    get() = toSyncProviderSource().displayName
