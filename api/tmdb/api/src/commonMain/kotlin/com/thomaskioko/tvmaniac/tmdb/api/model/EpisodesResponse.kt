package com.thomaskioko.tvmaniac.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class EpisodesResponse(
    @SerialName("air_date") var airDate: String? = null,
    @SerialName("episode_number") var episodeNumber: Int,
    @SerialName("id") var id: Int,
    @SerialName("name") var name: String,
    @SerialName("overview") var overview: String,
    @SerialName("runtime") var runtime: Int? = null,
    @SerialName("season_number") var seasonNumber: Int,
    @SerialName("show_id") var showId: Int,
    @SerialName("still_path") var stillPath: String? = null,
    @SerialName("vote_average") var voteAverage: Double,
    @SerialName("vote_count") var voteCount: Int,
    @SerialName("guest_stars") val guestStars: List<TmdbGuestStarResponse>? = emptyList(),
    @SerialName("crew") val crew: List<TmdbEpisodeCrewResponse>? = emptyList(),
)

@Serializable
public data class TmdbGuestStarResponse(
    @SerialName("id") val id: Long? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("character") val character: String? = null,
    @SerialName("order") val order: Int? = null,
    @SerialName("profile_path") val profilePath: String? = null,
)

@Serializable
public data class TmdbEpisodeCrewResponse(
    @SerialName("id") val id: Long? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("job") val job: String? = null,
    @SerialName("department") val department: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
)
