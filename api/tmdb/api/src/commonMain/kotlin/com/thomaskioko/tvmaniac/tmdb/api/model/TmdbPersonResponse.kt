package com.thomaskioko.tvmaniac.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class TmdbPersonResponse(
    @SerialName("id") val id: Long? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("biography") val biography: String? = null,
    @SerialName("birthday") val birthday: String? = null,
    @SerialName("deathday") val deathday: String? = null,
    @SerialName("place_of_birth") val placeOfBirth: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("tv_credits") val tvCredits: TmdbPersonTvCreditsResponse? = null,
)

@Serializable
public data class TmdbPersonTvCreditsResponse(
    @SerialName("cast") val cast: List<TmdbPersonCreditResponse>? = null,
    @SerialName("crew") val crew: List<TmdbPersonCreditResponse>? = null,
)

@Serializable
public data class TmdbPersonCreditResponse(
    @SerialName("id") val id: Long? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Long? = null,
    @SerialName("character") val character: String? = null,
    @SerialName("job") val job: String? = null,
    @SerialName("episode_count") val episodeCount: Int? = null,
)
