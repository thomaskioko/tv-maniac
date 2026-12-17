package com.thomaskioko.tvmaniac.profile.presenter

import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileAuthProvider
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileSyncProvider

internal fun AuthProviderOption.toProfileAuthProvider(): ProfileAuthProvider = ProfileAuthProvider(
    provider = provider.toProfileSyncProvider(),
    label = label,
)

internal fun SyncProviderSource.toProfileSyncProvider(): ProfileSyncProvider = when (this) {
    SyncProviderSource.TRAKT -> ProfileSyncProvider.Trakt
    SyncProviderSource.SIMKL -> ProfileSyncProvider.Simkl
}

internal fun ProfileSyncProvider.toSyncProviderSource(): SyncProviderSource = when (this) {
    ProfileSyncProvider.Trakt -> SyncProviderSource.TRAKT
    ProfileSyncProvider.Simkl -> SyncProviderSource.SIMKL
}
