package com.thomaskioko.tvmaniac.myshows.presenter

public data class MyShowsState(
    val selectedPage: Int = 0,
    val continueWatchingTitle: String = "",
    val startWatchingTitle: String = "",
    val query: String = "",
    val isSearchActive: Boolean = false,
    val listStyle: MyShowsListStyle = MyShowsListStyle.Grid,
    val isListStyleLocked: Boolean = false,
    val sortOption: MyShowsSortOption = MyShowsSortOption.AddedDesc,
    val showRefreshIndicator: Boolean = false,
)
