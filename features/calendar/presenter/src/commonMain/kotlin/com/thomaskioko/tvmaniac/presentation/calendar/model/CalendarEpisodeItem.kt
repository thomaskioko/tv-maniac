package com.thomaskioko.tvmaniac.presentation.calendar.model

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class CalendarEpisodeItem(
    val showId: Long,
    val episodeId: Long?,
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
    val seasonId: Long? = null,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val isWatched: Boolean = false,
    val hasAired: Boolean = false,
    val isShowFollowed: Boolean = false,
    val menuItems: ImmutableList<EpisodeMenuItemModel> = persistentListOf(),
)
