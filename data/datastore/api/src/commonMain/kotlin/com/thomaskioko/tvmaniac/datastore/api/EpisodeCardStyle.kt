package com.thomaskioko.tvmaniac.datastore.api

public enum class EpisodeCardStyle {
    DETAILED,
    COMPACT,
    POSTER,
    ;

    public val next: EpisodeCardStyle
        get() = entries[(ordinal + 1) % entries.size]
}
