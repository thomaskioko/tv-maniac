package com.thomaskioko.tvmaniac.episodeactions.presenter

public data class EpisodeActionTarget(
    val showId: Long,
    val seasonId: Long,
    val episodeId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val isWatched: Boolean,
    val hasAired: Boolean,
    val isShowFollowed: Boolean,
    val canOpenSeason: Boolean,
)
