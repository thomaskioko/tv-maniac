package com.thomaskioko.tvmaniac.myshows.presenter

public sealed interface MyShowsAction {
    public data class SelectPage(val index: Int) : MyShowsAction

    public data class QueryChanged(val query: String) : MyShowsAction

    public data object ClearQuery : MyShowsAction

    public data object ToggleSearch : MyShowsAction

    public data class ChangeListStyle(val listStyle: MyShowsListStyle) : MyShowsAction

    public data object UpgradeClicked : MyShowsAction

    public data class ChangeSortOption(val sortOption: MyShowsSortOption) : MyShowsAction
}
