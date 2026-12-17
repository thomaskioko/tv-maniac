package com.thomaskioko.tvmaniac.search.presenter

import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory

public sealed interface SearchShowAction

public data object BackClicked : SearchShowAction
public data object ClearQuery : SearchShowAction
public data class MessageShown(val id: Long) : SearchShowAction
public data object ReloadShowContent : SearchShowAction
public data class QueryChanged(val query: String) : SearchShowAction
public data object SearchSubmitted : SearchShowAction
public data class RecentSearchClicked(val query: String) : SearchShowAction
public data object ClearRecentSearches : SearchShowAction
public data class SearchShowClicked(val showId: Long) : SearchShowAction
public data class CategoryChanged(val category: SearchGenreCategory) : SearchShowAction
public data class GenreMoreClicked(val slug: String, val name: String) : SearchShowAction
