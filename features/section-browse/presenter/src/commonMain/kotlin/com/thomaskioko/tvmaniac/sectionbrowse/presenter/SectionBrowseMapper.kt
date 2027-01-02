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
        is SectionRowKey.Month -> "month:$isoMonth"
    }

internal fun BrowseSection.toSectionKind(): SectionKind = when (this) {
    BrowseSection.TRENDING -> SectionKind.TRENDING
    BrowseSection.POPULAR -> SectionKind.POPULAR
    BrowseSection.TOP_RATED -> SectionKind.TOP_RATED
    BrowseSection.COMING_SOON -> SectionKind.COMING_SOON
}

internal fun BrowseSection.toCategory(): Category = when (this) {
    BrowseSection.TRENDING -> Category.TRENDING_TODAY
    BrowseSection.POPULAR -> Category.POPULAR
    BrowseSection.TOP_RATED -> Category.TOP_RATED
    BrowseSection.COMING_SOON -> error("Coming Soon opens a list for each month")
}

internal fun BrowseSection.toGenreShowsListType(): GenreShowsListType = when (this) {
    BrowseSection.TRENDING -> GenreShowsListType.TRENDING
    BrowseSection.POPULAR -> GenreShowsListType.POPULAR
    BrowseSection.TOP_RATED -> GenreShowsListType.TOP_RATED
    BrowseSection.COMING_SOON -> error("Coming Soon has months, not genres")
}

internal fun List<SectionRow>.withoutEmptyLoadedRows(loads: Map<String, SectionRowLoad>): List<SectionRow> =
    filterNot { it.shows.isEmpty() && loads[it.key.id] == SectionRowLoad.Loaded }

internal fun List<SectionRow>.toRowModels(
    loads: Map<String, SectionRowLoad>,
    allTitle: String,
    formatMonth: (isoMonth: String) -> String,
    formatDay: (isoDate: String) -> String?,
): ImmutableList<SectionRowModel> = map { row ->
    val load = loads[row.key.id]
    SectionRowModel(
        id = row.key.id,
        title = when (val key = row.key) {
            SectionRowKey.All -> allTitle
            is SectionRowKey.Genre -> key.name
            is SectionRowKey.Month -> formatMonth(key.isoMonth)
        },
        shows = row.shows.map { show ->
            when (row.key) {
                is SectionRowKey.Month -> show.toSectionShow(date = show.firstAirDate?.let(formatDay))
                else -> show.toSectionShow(score = show.voteAverage?.let(::roundedScore))
            }
        }.toImmutableList(),
        isLoading = row.shows.isEmpty() && load !is SectionRowLoad.Failed,
        error = (load as? SectionRowLoad.Failed)?.message?.takeIf { row.shows.isEmpty() },
    )
}.toImmutableList()

private fun ShowEntity.toSectionShow(score: Double? = null, date: String? = null): SectionShowModel = SectionShowModel(
    showId = showId,
    title = title,
    posterUrl = posterPath,
    inLibrary = inLibrary,
    score = score,
    date = date,
)
