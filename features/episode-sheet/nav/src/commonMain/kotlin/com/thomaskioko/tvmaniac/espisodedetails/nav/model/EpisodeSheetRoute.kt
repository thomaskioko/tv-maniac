package com.thomaskioko.tvmaniac.espisodedetails.nav.model

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonIgnoreUnknownKeys
public data class EpisodeSheetParam(
    val episodeId: Long,
)

@Serializable
public data class EpisodeSheetRoute(
    val param: EpisodeSheetParam,
) : NavRoute, OverlayRoute
