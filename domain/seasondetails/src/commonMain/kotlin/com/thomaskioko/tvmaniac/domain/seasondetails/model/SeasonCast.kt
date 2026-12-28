package com.thomaskioko.tvmaniac.domain.seasondetails.model

public data class SeasonCast(
    val id: Long,
    val name: String,
    val profilePath: String?,
    val characterName: String,
    val episodeCount: Long?,
)
