package com.thomaskioko.tvmaniac.domain.discover.model

import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity

public enum class SectionKind {
    TRENDING,
    POPULAR,
    TOP_RATED,
    COMING_SOON,
}

public sealed interface SectionRowKey {
    public data object All : SectionRowKey

    public data class Genre(val slug: String, val name: String) : SectionRowKey

    public data class Month(val isoMonth: String) : SectionRowKey
}

public data class SectionRow(
    val key: SectionRowKey,
    val shows: List<ShowEntity>,
)
