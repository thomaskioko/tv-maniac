package com.thomaskioko.tvmaniac.shows.api

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.db.Provider
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun SyncProviderSource.toDbProvider(): Provider = when (this) {
    SyncProviderSource.TRAKT -> Provider.TRAKT
    SyncProviderSource.SIMKL -> Provider.SIMKL
}
