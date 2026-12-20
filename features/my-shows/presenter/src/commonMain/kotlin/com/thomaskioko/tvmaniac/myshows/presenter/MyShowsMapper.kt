package com.thomaskioko.tvmaniac.myshows.presenter

import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.watchlistprefs.api.model.WatchlistSortOption

internal fun ListStyle.toPresenter(): MyShowsListStyle = when (this) {
    ListStyle.GRID -> MyShowsListStyle.Grid
    ListStyle.LIST -> MyShowsListStyle.List
    ListStyle.COMPACT -> MyShowsListStyle.Compact
    ListStyle.DETAILED -> MyShowsListStyle.Detailed
}

internal fun MyShowsListStyle.toData(): ListStyle = when (this) {
    MyShowsListStyle.Grid -> ListStyle.GRID
    MyShowsListStyle.List -> ListStyle.LIST
    MyShowsListStyle.Compact -> ListStyle.COMPACT
    MyShowsListStyle.Detailed -> ListStyle.DETAILED
}

internal fun WatchlistSortOption.toPresenter(): MyShowsSortOption = when (this) {
    WatchlistSortOption.ADDED_DESC -> MyShowsSortOption.AddedDesc
    WatchlistSortOption.ADDED_ASC -> MyShowsSortOption.AddedAsc
    WatchlistSortOption.RELEASED_DESC -> MyShowsSortOption.ReleasedDesc
    WatchlistSortOption.RELEASED_ASC -> MyShowsSortOption.ReleasedAsc
    WatchlistSortOption.TITLE_ASC -> MyShowsSortOption.TitleAsc
    WatchlistSortOption.TITLE_DESC -> MyShowsSortOption.TitleDesc
}

internal fun MyShowsSortOption.toData(): WatchlistSortOption = when (this) {
    MyShowsSortOption.AddedDesc -> WatchlistSortOption.ADDED_DESC
    MyShowsSortOption.AddedAsc -> WatchlistSortOption.ADDED_ASC
    MyShowsSortOption.ReleasedDesc -> WatchlistSortOption.RELEASED_DESC
    MyShowsSortOption.ReleasedAsc -> WatchlistSortOption.RELEASED_ASC
    MyShowsSortOption.TitleAsc -> WatchlistSortOption.TITLE_ASC
    MyShowsSortOption.TitleDesc -> WatchlistSortOption.TITLE_DESC
}
