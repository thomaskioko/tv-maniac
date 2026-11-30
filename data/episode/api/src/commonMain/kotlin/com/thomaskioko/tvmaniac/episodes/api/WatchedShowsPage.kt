package com.thomaskioko.tvmaniac.episodes.api

public data class WatchedShowsPage<T>(
    val shows: List<T>,
    val providerShowCount: Int = shows.size,
    val pageCount: Int? = null,
)
