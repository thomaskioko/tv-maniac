package com.thomaskioko.tvmaniac.accountmanager.api

public enum class SyncProviderSource {
    TRAKT,
    SIMKL,
}

public val SyncProviderSource.displayName: String
    get() = when (this) {
        SyncProviderSource.TRAKT -> "Trakt"
        SyncProviderSource.SIMKL -> "Simkl"
    }
