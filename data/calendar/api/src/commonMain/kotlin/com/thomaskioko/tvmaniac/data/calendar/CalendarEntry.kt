package com.thomaskioko.tvmaniac.data.calendar

public data class CalendarEntry(
    val showId: Long,
    val episodeId: Long?,
    val seasonId: Long?,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String?,
    val airDate: Long,
    val hasAirTime: Boolean,
    val showTitle: String,
    val showPosterPath: String?,
    val network: String?,
    val runtime: Int?,
    val overview: String?,
    val rating: Double?,
    val votes: Int?,
    val isWatched: Boolean,
    val hasAired: Boolean,
    val isShowFollowed: Boolean,
)
