package com.thomaskioko.tvmaniac.episodedetails.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import kotlinx.serialization.Serializable

@Serializable
public data class EpisodeDetailsRoute(public val param: EpisodeDetailsParam) : NavRoute
