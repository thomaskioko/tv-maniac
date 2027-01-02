package com.thomaskioko.tvmaniac.data.calendar

import kotlinx.datetime.LocalDate

public data class RemoteCalendarEntry(
    val tmdbId: Long,
    val episodeTraktId: Long?,
    val showTitle: String,
    val episodeTitle: String?,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val firstAiredIso: String,
    val runtime: Int?,
    val overview: String?,
    val rating: Double?,
    val votes: Int?,
    val dayWithoutAirTime: LocalDate? = null,
)
