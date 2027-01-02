package com.thomaskioko.tvmaniac.simkl.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class SimklCalendarResponse(
    @SerialName("calendar") val calendar: List<SimklCalendarEntry>,
    @SerialName("metadata") val metadata: Map<String, SimklCalendarShow>,
)

@Serializable
public data class SimklCalendarEntry(
    @SerialName("simkl_id") val simklId: Long,
    @SerialName("date") val date: String,
    @SerialName("has_time") val hasTime: Boolean = true,
    @SerialName("episode") val episode: SimklCalendarEpisode? = null,
)

@Serializable
public data class SimklCalendarEpisode(
    @SerialName("season") val season: Int? = null,
    @SerialName("episode") val episode: Int? = null,
)

@Serializable
public data class SimklCalendarShow(
    @SerialName("title") val title: String? = null,
    @SerialName("ids") val ids: SimklCalendarIds? = null,
)

@Serializable
public data class SimklCalendarIds(
    @SerialName("tmdb") val tmdb: String? = null,
)
