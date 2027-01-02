package com.thomaskioko.tvmaniac.sectionbrowse.presenter

import com.thomaskioko.tvmaniac.domain.discover.model.SectionKind
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRow
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRowKey
import com.thomaskioko.tvmaniac.domain.episode.roundedScore
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionRowModel
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionShowModel
import com.thomaskioko.tvmaniac.shows.api.model.Category
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal val SectionRowKey.id: String
    get() = when (this) {
        SectionRowKey.All -> "all"
        is SectionRowKey.Genre -> "genre:$slug"
    }

internal fun BrowseSection.toSectionKind(): SectionKind = when (this) {
    BrowseSection.TRENDING -> SectionKind.TRENDING
    BrowseSection.POPULAR -> SectionKind.POPULAR
    BrowseSection.TOP_RATED -> SectionKind.TOP_RATED
}

internal fun BrowseSection.toCategory(): Category = when (this) {
    BrowseSection.TRENDING -> Category.TRENDING_TODAY
    BrowseSection.POPULAR -> Category.POPULAR
    BrowseSection.TOP_RATED -> Category.TOP_RATED
}

internal fun BrowseSection.toGenreShowsListType(): GenreShowsListType = when (this) {
    BrowseSection.TRENDING -> GenreShowsListType.TRENDING
    BrowseSection.POPULAR -> GenreShowsListType.POPULAR
    BrowseSection.TOP_RATED -> GenreShowsListType.TOP_RATED
}

internal fun List<SectionRow>.withoutEmptyLoadedRows(loads: Map<String, SectionRowLoad>): List<SectionRow> =
    filterNot { it.shows.isEmpty() && loads[it.key.id] == SectionRowLoad.Loaded }

internal fun List<SectionRow>.toRowModels(
    loads: Map<String, SectionRowLoad>,
    allTitle: String,
): ImmutableList<SectionRowModel> = map { row ->
    val load = loads[row.key.id]
    SectionRowModel(
        id = row.key.id,
        title = when (val key = row.key) {
            SectionRowKey.All -> allTitle
            is SectionRowKey.Genre -> key.name
        },
        shows = row.shows.map { it.toSectionShow() }.toImmutableList(),
        isLoading = row.shows.isEmpty() && load !is SectionRowLoad.Failed,
        error = (load as? SectionRowLoad.Failed)?.message?.takeIf { row.shows.isEmpty() },
    )
}.toImmutableList()

private fun ShowEntity.toSectionShow(): SectionShowModel = SectionShowModel(
    showId = showId,
    title = title,
    posterUrl = posterPath,
    inLibrary = inLibrary,
    score = voteAverage?.let(::roundedScore),
)
