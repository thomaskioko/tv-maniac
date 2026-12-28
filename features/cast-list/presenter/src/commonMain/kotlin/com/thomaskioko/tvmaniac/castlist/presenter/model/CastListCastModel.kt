package com.thomaskioko.tvmaniac.castlist.presenter.model

public data class CastListCastModel(
    val id: Long,
    val name: String,
    val profileUrl: String?,
    val characterName: String,
    val episodeCount: String?,
)
