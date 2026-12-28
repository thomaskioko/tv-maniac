package com.thomaskioko.tvmaniac.continuewatching.presenter

import com.thomaskioko.tvmaniac.continuewatching.presenter.model.ContinueWatchingItem
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.SectionedEpisodes
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.SectionedItems
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.UpNextEpisodeItem
import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextEpisodeInfo
import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextSections
import com.thomaskioko.tvmaniac.domain.continuewatching.model.WatchlistSections
import com.thomaskioko.tvmaniac.domain.episode.episodeCode
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.watchlistprefs.api.model.WatchlistSortOption
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Inject
internal class ContinueWatchingMapper(
    private val localizer: Localizer,
) {
    public fun resolveLabels(query: String): ContinueWatchingLabels = ContinueWatchingLabels(
        watchingTitle = localizer.getString(StringResourceKey.TitleWatching),
        staleTitle = localizer.getString(StringResourceKey.TitleNotWatchedForWhile),
        upToDate = localizer.getString(StringResourceKey.LabelUpToDate),
        premiereBadge = localizer.getString(StringResourceKey.BadgePremiere),
        newBadge = localizer.getString(StringResourceKey.BadgeNew),
        emptyTitle = localizer.getString(
            if (query.isBlank()) {
                StringResourceKey.LabelWatchlistEmptyInProgress
            } else {
                StringResourceKey.GenericEmptyContent
            },
        ),
        emptyResultMessage = if (query.isNotBlank()) {
            localizer.getString(StringResourceKey.LabelWatchlistEmptyResult, query)
        } else {
            ""
        },
    )

    internal fun watchedLabel(row: UpNextEpisodeItem): String {
        val code = episodeCode(row.seasonNumber, row.episodeNumber)
        return if (row.episodeTitle.isBlank()) {
            localizer.getString(StringResourceKey.LabelEpisodeWatchedWithoutName, code)
        } else {
            localizer.getString(StringResourceKey.LabelEpisodeWatched, code, row.episodeTitle)
        }
    }

    internal fun toSectionedItems(
        sections: WatchlistSections,
        sortOption: WatchlistSortOption,
    ): SectionedItems {
        val sectioned = sections.toPresenter()
        return SectionedItems(
            watchNext = sectioned.watchNext.sortedItems(sortOption),
            stale = sectioned.stale.sortedItems(sortOption),
        )
    }

    internal fun toSectionedEpisodes(
        sections: UpNextSections,
        sortOption: WatchlistSortOption,
    ): SectionedEpisodes = UpNextSections(
        watchNext = sections.watchNext.sortedEpisodes(sortOption),
        stale = sections.stale.sortedEpisodes(sortOption),
    ).toPresenter()

    private fun List<ContinueWatchingItem>.sortedItems(sortOption: WatchlistSortOption): ImmutableList<ContinueWatchingItem> =
        applySorting(
            sortOption = sortOption,
            title = { it.title },
            year = { it.year },
            lastWatchedAt = { it.lastWatchedAt },
        ).toImmutableList()

    private fun List<UpNextEpisodeInfo>.sortedEpisodes(sortOption: WatchlistSortOption): List<UpNextEpisodeInfo> =
        applySorting(
            sortOption = sortOption,
            title = { it.showName },
            year = { it.showYear },
            lastWatchedAt = { it.lastWatchedAt },
        )

    private fun <T> List<T>.applySorting(
        sortOption: WatchlistSortOption,
        title: (T) -> String,
        year: (T) -> String?,
        lastWatchedAt: (T) -> Long?,
    ): List<T> = when (sortOption) {
        WatchlistSortOption.ADDED_DESC -> sortedByDescending { lastWatchedAt(it) ?: 0L }
        WatchlistSortOption.ADDED_ASC -> sortedBy { lastWatchedAt(it) ?: Long.MAX_VALUE }
        WatchlistSortOption.RELEASED_DESC -> sortedByDescending { year(it).orEmpty() }
        WatchlistSortOption.RELEASED_ASC -> sortedBy { year(it).orEmpty() }
        WatchlistSortOption.TITLE_ASC -> sortedBy { title(it).lowercase() }
        WatchlistSortOption.TITLE_DESC -> sortedByDescending { title(it).lowercase() }
    }
}
