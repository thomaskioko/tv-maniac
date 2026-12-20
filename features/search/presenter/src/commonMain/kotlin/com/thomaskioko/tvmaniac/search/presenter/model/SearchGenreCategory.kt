package com.thomaskioko.tvmaniac.search.presenter.model

import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType

public enum class SearchGenreCategory {
    Popular,
    Trending,
    TopRated,
    MostWatched,
}

internal fun GenreShowCategory.toSearchGenreCategory(): SearchGenreCategory = when (this) {
    GenreShowCategory.POPULAR -> SearchGenreCategory.Popular
    GenreShowCategory.TRENDING -> SearchGenreCategory.Trending
    GenreShowCategory.TOP_RATED -> SearchGenreCategory.TopRated
    GenreShowCategory.MOST_WATCHED -> SearchGenreCategory.MostWatched
}

internal fun SearchGenreCategory.toGenreShowCategory(): GenreShowCategory = when (this) {
    SearchGenreCategory.Popular -> GenreShowCategory.POPULAR
    SearchGenreCategory.Trending -> GenreShowCategory.TRENDING
    SearchGenreCategory.TopRated -> GenreShowCategory.TOP_RATED
    SearchGenreCategory.MostWatched -> GenreShowCategory.MOST_WATCHED
}

internal fun SearchGenreCategory.toGenreShowsListType(): GenreShowsListType = when (this) {
    SearchGenreCategory.Popular -> GenreShowsListType.POPULAR
    SearchGenreCategory.Trending -> GenreShowsListType.TRENDING
    SearchGenreCategory.TopRated -> GenreShowsListType.TOP_RATED
    SearchGenreCategory.MostWatched -> GenreShowsListType.MOST_WATCHED
}
