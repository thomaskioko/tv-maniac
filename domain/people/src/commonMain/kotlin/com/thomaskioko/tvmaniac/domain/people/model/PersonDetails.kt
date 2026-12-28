package com.thomaskioko.tvmaniac.domain.people.model

public data class PersonDetails(
    val id: Long,
    val name: String,
    val biography: String?,
    val birthday: String?,
    val placeOfBirth: String?,
    val profileUrl: String?,
    val roleInShow: String?,
    val episodesInShow: Long?,
    val shows: List<PersonShow>,
)

public data class PersonShow(
    val showTmdbId: Long,
    val title: String,
    val posterUrl: String?,
    val role: String?,
    val episodeCount: Long?,
    val firstAirYear: Long?,
)
