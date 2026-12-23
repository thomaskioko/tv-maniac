package com.thomaskioko.tvmaniac.search.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState.BrowsingGenres
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState.Error
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState.InitialLoading
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState.SearchEmpty
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState.SearchLoading
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState.SearchResults
import com.thomaskioko.tvmaniac.search.presenter.model.CategoryItem
import com.thomaskioko.tvmaniac.search.presenter.model.GenreRowModel
import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory
import com.thomaskioko.tvmaniac.search.presenter.model.ShowItem
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

public sealed interface SearchUiState {
    public data object InitialLoading : SearchUiState
    public data class BrowsingGenres(
        val genreRows: ImmutableList<GenreRowModel>,
        val recentSearches: ImmutableList<String>,
        val selectedCategory: SearchGenreCategory,
        val categoryTitle: String,
        val categories: ImmutableList<CategoryItem>,
        val isRefreshing: Boolean,
    ) : SearchUiState
    public data class SearchResults(
        val results: ImmutableList<ShowItem>,
        val isUpdating: Boolean,
    ) : SearchUiState
    public data object SearchLoading : SearchUiState
    public data object SearchEmpty : SearchUiState
    public data class Error(val message: String) : SearchUiState
}

public data class SearchShowState(
    val query: String = "",
    val isUpdating: Boolean = false,
    val isRefreshing: Boolean = true,
    val message: UiMessage? = null,
    val searchResults: ImmutableList<ShowItem> = persistentListOf(),
    val genreRows: ImmutableList<GenreRowModel> = persistentListOf(),
    val recentSearches: ImmutableList<String> = persistentListOf(),
    val selectedCategory: SearchGenreCategory = SearchGenreCategory.Popular,
    val categoryTitle: String = "",
    val categories: ImmutableList<CategoryItem> = persistentListOf(),
) {
    private val isSearchableQuery: Boolean
        get() = query.trim().length >= SEARCH_QUERY_LENGTH

    public val uiState: SearchUiState
        get() = when {
            message != null && searchResults.isEmpty() && message.blocksContent() -> Error(message.message)
            searchResults.isNotEmpty() -> SearchResults(searchResults, isUpdating)
            isSearchableQuery && isUpdating -> SearchLoading
            isSearchableQuery && searchResults.isEmpty() -> SearchEmpty
            isRefreshing && genreRows.isEmpty() -> InitialLoading
            genreRows.isNotEmpty() -> BrowsingGenres(genreRows, recentSearches, selectedCategory, categoryTitle, categories, isRefreshing)
            else -> InitialLoading
        }

    private fun UiMessage.blocksContent(): Boolean =
        if (isSearchableQuery) sourceId == SEARCH_SOURCE_ID else genreRows.isEmpty()

    public companion object {
        internal const val SEARCH_SOURCE_ID: String = "Search"
        public const val SEARCH_QUERY_LENGTH: Int = 2
        public val LOCAL_SUGGESTION_DEBOUNCE: Duration = 100.milliseconds
        public val NETWORK_DEBOUNCE: Duration = 300.milliseconds
        public val Empty: SearchShowState = SearchShowState()
    }
}
