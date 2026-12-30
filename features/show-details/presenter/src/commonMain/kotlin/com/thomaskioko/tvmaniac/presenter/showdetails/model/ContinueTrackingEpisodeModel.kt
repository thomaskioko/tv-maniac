package com.thomaskioko.tvmaniac.presenter.showdetails.model

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class ContinueTrackingEpisodeModel(
    val episodeId: Long,
    val seasonId: Long,
    val showId: Long,
    val episodeNumber: Long,
    val seasonNumber: Long,
    val episodeNumberFormatted: String,
    val episodeTitle: String,
    val imageUrl: String?,
    val isWatched: Boolean,
    val daysUntilAir: Int?,
    val hasAired: Boolean,
    val menuItems: ImmutableList<EpisodeMenuItemModel> = persistentListOf(),
    val badge: EpisodeCardBadge? = null,
    val airDate: String? = null,
    val overview: String? = null,
    val runtime: String? = null,
    val rating: Double? = null,
    val isMarkPending: Boolean = false,
    val watchedLabel: String? = null,
)
