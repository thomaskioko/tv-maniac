package com.thomaskioko.tvmaniac.data.library.model

public data class WatchlistSyncResult(
    val notFoundCount: Int,
    val notFoundTmdbIds: Set<Long> = emptySet(),
)
