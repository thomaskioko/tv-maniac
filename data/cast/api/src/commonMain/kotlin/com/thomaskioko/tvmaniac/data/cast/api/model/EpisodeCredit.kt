package com.thomaskioko.tvmaniac.data.cast.api.model

import com.thomaskioko.tvmaniac.db.EpisodeCreditKind

public data class EpisodeCredit(
    val personId: Long,
    val name: String,
    val role: String,
    val kind: EpisodeCreditKind,
    val profilePath: String?,
)
