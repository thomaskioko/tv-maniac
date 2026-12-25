package com.thomaskioko.tvmaniac.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class TmdbAggregateCreditsResponse(
    @SerialName("cast") val cast: List<TmdbAggregateCastResponse> = emptyList(),
    @SerialName("crew") val crew: List<TmdbAggregateCrewResponse> = emptyList(),
)

@Serializable
public data class TmdbAggregateCastResponse(
    @SerialName("id") val id: Long = 0,
    @SerialName("name") val name: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("popularity") val popularity: Double? = null,
    @SerialName("total_episode_count") val totalEpisodeCount: Int? = null,
    @SerialName("roles") val roles: List<TmdbRoleResponse> = emptyList(),
)

@Serializable
public data class TmdbRoleResponse(
    @SerialName("character") val character: String = "",
    @SerialName("episode_count") val episodeCount: Int? = null,
)

@Serializable
public data class TmdbAggregateCrewResponse(
    @SerialName("id") val id: Long = 0,
    @SerialName("name") val name: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("department") val department: String = "",
    @SerialName("total_episode_count") val totalEpisodeCount: Int? = null,
    @SerialName("jobs") val jobs: List<TmdbJobResponse> = emptyList(),
)

@Serializable
public data class TmdbJobResponse(
    @SerialName("job") val job: String = "",
    @SerialName("episode_count") val episodeCount: Int? = null,
)
