package com.thomaskioko.tvmaniac.data.library.model

public data class WatchlistShowIds(
    val tmdbId: Long,
    val traktId: Long? = null,
    val simklId: Long? = null,
)
