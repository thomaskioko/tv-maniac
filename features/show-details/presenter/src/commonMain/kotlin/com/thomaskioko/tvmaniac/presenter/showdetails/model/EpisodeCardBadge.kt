package com.thomaskioko.tvmaniac.presenter.showdetails.model

public data class EpisodeCardBadge(
    val type: EpisodeCardBadgeType,
    val label: String,
)

public enum class EpisodeCardBadgeType {
    UP_NEXT,
    WATCHED,
}
