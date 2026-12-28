package com.thomaskioko.tvmaniac.episodes.api.model

public data class EpisodeWatch(
    val id: String,
    val watchedAt: Long?,
    val isRewatch: Boolean,
)
