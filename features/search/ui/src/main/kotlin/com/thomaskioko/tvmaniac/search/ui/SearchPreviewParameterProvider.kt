package com.thomaskioko.tvmaniac.search.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.search.presenter.SearchShowState
import com.thomaskioko.tvmaniac.search.presenter.model.CategoryItem
import com.thomaskioko.tvmaniac.search.presenter.model.GenreRowModel
import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory
import com.thomaskioko.tvmaniac.search.presenter.model.ShowItem
import kotlinx.collections.immutable.toImmutableList

internal class SearchPreviewParameterProvider : PreviewParameterProvider<SearchShowState> {
    override val values: Sequence<SearchShowState>
        get() {
            return sequenceOf(
                SearchShowState(
                    query = "test query",
                    isRefreshing = false,
                ),
                SearchShowState(
                    message = UiMessage(message = "Couldn't search. No response from TMDB. Check your connection and try again."),
                ),
                SearchShowState(
                    isRefreshing = false,
                    genreRows = createGenreRowList(),
                    selectedCategory = SearchGenreCategory.Popular,
                    categoryTitle = "Category",
                    categories = previewCategories(),
                ),
                SearchShowState(
                    isRefreshing = false,
                    genreRows = createGenreRowList(),
                    recentSearches = createRecentSearchesList(),
                    selectedCategory = SearchGenreCategory.Popular,
                    categoryTitle = "Category",
                    categories = previewCategories(),
                ),
                SearchShowState(
                    query = "loki",
                    isRefreshing = false,
                    searchResults = createDiscoverShowList(),
                ),
                SearchShowState(
                    query = "loki",
                    isUpdating = true,
                    isRefreshing = false,
                ),
                SearchShowState(
                    isRefreshing = true,
                ),
            )
        }
}

internal fun createDiscoverShowList(size: Int = 5) = List(size) { index ->
    discoverShow.copy(
        tmdbId = discoverShow.tmdbId + index.toLong(),
        showId = discoverShow.showId + index.toLong(),
        inLibrary = index == 0,
        year = if (index == 1) null else discoverShow.year,
        episodeCount = discoverShow.episodeCount?.plus(index),
    )
}.toImmutableList()

internal val discoverShow = ShowItem(
    tmdbId = 84958,
    showId = 84958,
    title = "Loki",
    posterImageUrl = null,
    overview = "After stealing the Tesseract during the events of Avengers: Endgame, an ",
    status = "Ended",
    year = "2019",
    episodeCount = 62,
    inLibrary = false,
)

internal fun createGenreRowList() = listOf(
    GenreRowModel(
        slug = "action",
        name = "Action",
        subtitle = "Non-stop thrill and action",
        shows = List(5) {
            ShowItem(
                showId = 84958L + it,
                tmdbId = 84958L + it,
                title = "Loki",
                posterImageUrl = null,
                inLibrary = false,
            )
        }.toImmutableList(),
    ),
    GenreRowModel(
        slug = "comedy",
        name = "Comedy",
        subtitle = "Guaranteed laughs in every episode",
        shows = List(5) {
            ShowItem(
                showId = 94958L + it,
                tmdbId = 94958L + it,
                title = "Ted Lasso",
                posterImageUrl = null,
                inLibrary = false,
            )
        }.toImmutableList(),
    ),
).toImmutableList()

internal fun createRecentSearchesList() = listOf(
    "Breaking Bad",
    "Loki",
    "The Bear",
).toImmutableList()

internal fun previewCategories() = listOf(
    CategoryItem(SearchGenreCategory.Popular, "Popular"),
    CategoryItem(SearchGenreCategory.Trending, "Trending"),
    CategoryItem(SearchGenreCategory.TopRated, "Top Rated"),
    CategoryItem(SearchGenreCategory.MostWatched, "Most Watched"),
).toImmutableList()
