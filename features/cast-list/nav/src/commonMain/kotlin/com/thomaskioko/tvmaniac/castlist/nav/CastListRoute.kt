package com.thomaskioko.tvmaniac.castlist.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import kotlinx.serialization.Serializable

@Serializable
public data class CastListRoute(
    val showId: Long,
) : NavRoute, OverlayRoute
