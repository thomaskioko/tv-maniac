package com.thomaskioko.tvmaniac.episodetracking.nav

public enum class EpisodeMenuItem {
    MarkWatched,
    MarkUnwatched,
    MarkUpToHere,
    MarkSeason,
    OpenShow,
    OpenSeason,
    Rate,
    StopTracking,
}

public data class EpisodeMenuItemModel(
    val item: EpisodeMenuItem,
    val label: String,
    val isDestructive: Boolean,
    val startsGroup: Boolean,
)
