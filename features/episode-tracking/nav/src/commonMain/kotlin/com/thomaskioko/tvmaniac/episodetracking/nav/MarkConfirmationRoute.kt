package com.thomaskioko.tvmaniac.episodetracking.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import kotlinx.serialization.Serializable

@Serializable
public enum class MarkConfirmationKind {
    UP_TO_EPISODE,
    SEASON,
    UNWATCH,
}

@Serializable
public data class MarkConfirmationParam(
    val kind: MarkConfirmationKind,
    val showId: Long,
    val episodeId: Long = 0,
    val seasonNumber: Long = 0,
    val episodeNumber: Long = 0,
)

@Serializable
public data class MarkConfirmationRoute(
    val param: MarkConfirmationParam,
) : NavRoute, OverlayRoute
