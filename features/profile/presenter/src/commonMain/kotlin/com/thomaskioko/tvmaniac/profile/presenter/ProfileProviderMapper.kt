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
    SyncProviderSource.TRAKT -> ProfileSyncProvider.TRAKT
    SyncProviderSource.SIMKL -> ProfileSyncProvider.SIMKL
}

internal fun ProfileSyncProvider.toSyncProviderSource(): SyncProviderSource = when (this) {
    ProfileSyncProvider.TRAKT -> SyncProviderSource.TRAKT
    ProfileSyncProvider.SIMKL -> SyncProviderSource.SIMKL
}
