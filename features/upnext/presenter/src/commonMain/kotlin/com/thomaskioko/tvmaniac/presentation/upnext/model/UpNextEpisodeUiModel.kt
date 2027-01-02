package com.thomaskioko.tvmaniac.presentation.upnext.model

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class UpNextEpisodeUiModel(
    val showId: Long,
    val showName: String,
    val imageUrl: String?,
    val showStatus: String?,
    val showYear: String?,
    val episodeId: Long?,
    val episodeName: String?,
    val seasonId: Long?,
    val seasonNumber: Long?,
    val episodeNumber: Long?,
    val runtime: Long?,
    val overview: String?,
    val firstAired: Long?,
    val seasonCount: Long,
    val episodeCount: Long,
    val watchedCount: Long,
    val totalCount: Long,
    val formattedEpisodeNumber: String,
    val remainingEpisodes: Long,
    val formattedRuntime: String?,
    val contentDescription: String,
    val isNewSeason: Boolean = false,
    val timeLeft: String? = null,
    val rating: Double? = null,
    val voteCount: Long? = null,
    val menuItems: ImmutableList<EpisodeMenuItemModel> = persistentListOf(),
    val watchedLabel: String? = null,
)
