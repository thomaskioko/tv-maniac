package com.thomaskioko.tvmaniac.domain.calendar.model

public data class GroupedEpisodeEntry(
    val showId: Long,
    val episodeId: Long?,
    val seasonId: Long?,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val showTitle: String,
    val posterUrl: String?,
    val episodeInfo: String,
    val airTime: String?,
    val network: String?,
    val additionalEpisodesCount: Int,
    val overview: String?,
    val rating: Double?,
    val votes: Int?,
    val runtime: Int?,
    val formattedAirDate: String?,
    val isWatched: Boolean,
    val hasAired: Boolean,
    val isShowFollowed: Boolean,
)
