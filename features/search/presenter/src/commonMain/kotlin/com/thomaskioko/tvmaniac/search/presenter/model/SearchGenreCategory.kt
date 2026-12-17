package com.thomaskioko.tvmaniac.search.presenter.model

import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory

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
