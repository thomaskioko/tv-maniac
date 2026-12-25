package com.thomaskioko.tvmaniac.seasondetails.presenter.model

public data class Cast(
    val id: Long,
    val name: String,
    val profileUrl: String? = null,
    val characterName: String,
    val episodeCount: String? = null,
)
