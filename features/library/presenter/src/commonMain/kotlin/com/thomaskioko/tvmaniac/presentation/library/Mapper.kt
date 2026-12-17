package com.thomaskioko.tvmaniac.presentation.library

import com.thomaskioko.tvmaniac.datastore.api.ListStyle

internal fun ListStyle.toPresenter(): LibraryListStyle = when (this) {
    ListStyle.GRID -> LibraryListStyle.Grid
    ListStyle.LIST -> LibraryListStyle.List
    ListStyle.COMPACT -> LibraryListStyle.Compact
    ListStyle.DETAILED -> LibraryListStyle.Detailed
}

internal fun LibraryListStyle.toData(): ListStyle = when (this) {
    LibraryListStyle.Grid -> ListStyle.GRID
    LibraryListStyle.List -> ListStyle.LIST
    LibraryListStyle.Compact -> ListStyle.COMPACT
    LibraryListStyle.Detailed -> ListStyle.DETAILED
}
