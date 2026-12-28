package com.thomaskioko.tvmaniac.watchdateselection.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import kotlinx.serialization.Serializable

@Serializable
public enum class WatchDateSelectionTarget {
    EPISODE,
    SEASON,
    SHOW,
}

@Serializable
public enum class WatchDateSelectionIntent {
    MARK,
    WATCH_AGAIN,
    EDIT,
}

@Serializable
public data class WatchDateSelectionParam(
    val target: WatchDateSelectionTarget,
    val showId: Long,
    val episodeId: Long = 0,
    val seasonNumber: Long = 0,
    val episodeNumber: Long = 0,
    val markPrevious: Boolean = false,
    val intent: WatchDateSelectionIntent = WatchDateSelectionIntent.MARK,
)

@Serializable
public data class WatchDateSelectionRoute(
    val param: WatchDateSelectionParam,
) : NavRoute, OverlayRoute
