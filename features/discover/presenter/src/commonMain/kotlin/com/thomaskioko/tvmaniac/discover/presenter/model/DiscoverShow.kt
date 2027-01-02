package com.thomaskioko.tvmaniac.discover.presenter.model

public data class DiscoverShow(
    val showId: Long,
    val tmdbId: Long,
    val title: String = "",
    val posterImageUrl: String? = null,
    val inLibrary: Boolean = false,
    val score: Double? = null,
    val date: String? = null,
    val overView: String? = "",
    val logoImageUrl: String? = null,
    val headerImageUrl: String? = null,
)
