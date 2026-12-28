package com.thomaskioko.tvmaniac.continuewatching.presenter.model

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class UpNextEpisodeItem(
    val showId: Long,
    val showName: String,
    val showPoster: String?,
    val episodeId: Long,
    val episodeTitle: String,
    val episodeNumberFormatted: String,
    val seasonId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val runtime: String?,
    val stillImage: String?,
    val overview: String,
    val badge: EpisodeBadge? = null,
    val remainingEpisodes: Int = 0,
    val watchedCount: Long = 0,
    val totalCount: Long = 0,
    val lastWatchedAt: Long? = null,
    val menuItems: ImmutableList<EpisodeMenuItemModel> = persistentListOf(),
    val watchedLabel: String? = null,
)
