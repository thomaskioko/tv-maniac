package com.thomaskioko.tvmaniac.sectionbrowse.presenter.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public enum class SectionIcon {
    GENRE,
    MONTH,
}

public data class SectionRowModel(
    val id: String,
    val title: String,
    val shows: ImmutableList<SectionShowModel> = persistentListOf(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

public data class SectionShowModel(
    val showId: Long,
    val title: String,
    val posterUrl: String?,
    val inLibrary: Boolean,
    val score: Double? = null,
    val date: String? = null,
)

public data class SectionBrowseLabels(
    val seeAll: String = "",
    val retry: String = "",
    val back: String = "",
)
