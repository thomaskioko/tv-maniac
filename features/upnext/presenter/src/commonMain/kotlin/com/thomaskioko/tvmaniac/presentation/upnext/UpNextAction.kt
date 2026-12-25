package com.thomaskioko.tvmaniac.presentation.upnext

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextSortOrder

public sealed interface UpNextAction {
    public data class EpisodeMenuItemClicked(val episodeId: Long, val item: EpisodeMenuItem) : UpNextAction
}

public data class UpNextShowClicked(val showId: Long) : UpNextAction

public data class MarkWatched(
    val showId: Long,
    val episodeId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
) : UpNextAction

public data class UpNextChangeSortOption(val sortOption: UpNextSortOrder) : UpNextAction

public data object RefreshUpNext : UpNextAction

public data object UpNextBackClicked : UpNextAction

public data class UpNextMessageShown(val id: Long) : UpNextAction

public data class OpenShow(val showId: Long) : UpNextAction

public data class OpenSeason(
    val showId: Long,
    val seasonId: Long,
    val seasonNumber: Long,
) : UpNextAction

public data class UnfollowShow(val showId: Long) : UpNextAction

public data class UpNextEpisodeLongPressed(val episodeId: Long) : UpNextAction

public data class MarkWatchedLongPressed(
    val showId: Long,
    val episodeId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
) : UpNextAction
