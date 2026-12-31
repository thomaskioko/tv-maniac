package com.thomaskioko.tvmaniac.whatsnew.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import kotlinx.serialization.Serializable

@Serializable
public data class WhatsNewRoute(
    val unseenOnly: Boolean,
) : NavRoute, OverlayRoute
