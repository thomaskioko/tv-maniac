package com.thomaskioko.tvmaniac.episodes.api.model

public data class TrackedShowEpisode(
    val showId: Long,
    val showName: String,
    val showPoster: String?,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val airDate: Long,
    val hasAirTime: Boolean,
)
