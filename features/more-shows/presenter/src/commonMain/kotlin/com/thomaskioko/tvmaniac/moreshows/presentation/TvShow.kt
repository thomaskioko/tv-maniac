package com.thomaskioko.tvmaniac.moreshows.presentation

public data class TvShow(
    val tmdbId: Long = 0,
    val showId: Long = 0,
    val title: String = "",
    val posterImageUrl: String? = null,
    val inLibrary: Boolean = false,
    val year: String? = null,
    val date: String? = null,
    val page: Long = 0,
)
