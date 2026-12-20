package com.thomaskioko.tvmaniac.presenter.search

import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.search.presenter.SearchShowState
import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory
import com.thomaskioko.tvmaniac.search.presenter.model.toGenreShowCategory
import com.thomaskioko.tvmaniac.search.presenter.model.toSearchGenreCategory
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SearchGenreCategoryTest {

    private val expectedPairs = mapOf(
        GenreShowCategory.POPULAR to SearchGenreCategory.Popular,
        GenreShowCategory.TRENDING to SearchGenreCategory.Trending,
        GenreShowCategory.TOP_RATED to SearchGenreCategory.TopRated,
        GenreShowCategory.MOST_WATCHED to SearchGenreCategory.MostWatched,
    )

    @Test
    fun `should map each genre show category to its search genre category given every genre show category`() {
        GenreShowCategory.entries.associateWith { it.toSearchGenreCategory() } shouldBe expectedPairs
    }

    @Test
    fun `should map each search genre category to its genre show category given every search genre category`() {
        SearchGenreCategory.entries.associateWith { it.toGenreShowCategory() } shouldBe
            expectedPairs.entries.associate { (genreShowCategory, searchGenreCategory) -> searchGenreCategory to genreShowCategory }
    }

    @Test
    fun `should select the category that popular maps to given an empty state`() {
        SearchShowState.Empty.selectedCategory shouldBe GenreShowCategory.POPULAR.toSearchGenreCategory()
    }
}
