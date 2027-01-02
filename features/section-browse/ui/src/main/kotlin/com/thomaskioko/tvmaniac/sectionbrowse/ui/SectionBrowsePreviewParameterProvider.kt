package com.thomaskioko.tvmaniac.sectionbrowse.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseState
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionBrowseLabels
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionRowModel
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionShowModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private const val ERROR = "Couldn't load shows."

private val shows = listOf("Loki" to 8.2, "Star Wars: Maul - Shadow Lord" to 7.5, "Andor" to null, "Severance" to 8.7)
    .mapIndexed { index, (title, score) ->
        SectionShowModel(showId = index + 1L, title = title, posterUrl = null, inLibrary = index == 1, score = score)
    }
    .toImmutableList()

private val rows = listOf("all" to "All", "genre:action" to "Action", "genre:comedy" to "Comedy", "genre:drama" to "Drama")
    .map { (id, title) -> SectionRowModel(id = id, title = title, shows = shows) }

internal val sectionBrowseContentState = SectionBrowseState(
    title = "Trending Today",
    subtitle = "By genre",
    rows = rows.toImmutableList(),
    isLoadingRows = false,
    labels = SectionBrowseLabels(seeAll = "See All", retry = "Retry", back = "Back"),
)

internal val sectionBrowseGenresLoadingState = sectionBrowseContentState.copy(
    rows = persistentListOf(rows.first().copy(shows = persistentListOf(), isLoading = true)),
    isLoadingRows = true,
)

internal val sectionBrowseRowsLoadingState = sectionBrowseContentState.copy(
    rows = rows.mapIndexed { index, row ->
        if (index == 0) row else row.copy(shows = persistentListOf(), isLoading = true)
    }.toImmutableList(),
)

internal val sectionBrowseRowErrorState = sectionBrowseContentState.copy(
    rows = rows.mapIndexed { index, row ->
        if (index == 1) row.copy(shows = persistentListOf(), error = ERROR) else row
    }.toImmutableList(),
)

internal val sectionBrowsePageErrorState = sectionBrowseContentState.copy(
    rows = persistentListOf(rows.first().copy(shows = persistentListOf(), error = ERROR)),
    loadError = ERROR,
)

internal val sectionBrowseGenresErrorState = sectionBrowseContentState.copy(
    rows = persistentListOf(rows.first()),
    loadError = ERROR,
)

internal val sectionBrowseEmptyState = sectionBrowseContentState.copy(rows = persistentListOf())

internal class SectionBrowsePreviewParameterProvider : PreviewParameterProvider<SectionBrowseState> {
    override val values: Sequence<SectionBrowseState> = sequenceOf(
        sectionBrowseContentState,
        sectionBrowseGenresLoadingState,
        sectionBrowseRowErrorState,
        sectionBrowsePageErrorState,
        sectionBrowseEmptyState,
    )
}
