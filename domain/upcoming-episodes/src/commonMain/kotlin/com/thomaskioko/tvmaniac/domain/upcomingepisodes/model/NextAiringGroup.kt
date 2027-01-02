package com.thomaskioko.tvmaniac.domain.upcomingepisodes.model

import kotlinx.datetime.LocalDate

public data class NextAiringGroup(
    val period: AiringPeriod,
    val shows: List<NextAiringShow>,
)

public sealed interface AiringPeriod {
    public data object ThisWeek : AiringPeriod
    public data object NextWeek : AiringPeriod
    public data class Month(val isoMonth: String) : AiringPeriod
}

public data class NextAiringShow(
    val showId: Long,
    val showName: String,
    val posterUrl: String?,
    val seasonNumber: Long,
    val firstEpisodeNumber: Long,
    val lastEpisodeNumber: Long,
    val date: LocalDate,
    val daysLeft: Int,
    val airTime: Long?,
)
