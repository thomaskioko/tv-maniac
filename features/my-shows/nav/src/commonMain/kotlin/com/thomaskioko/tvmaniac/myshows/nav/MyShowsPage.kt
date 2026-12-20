package com.thomaskioko.tvmaniac.myshows.nav

import kotlinx.coroutines.flow.Flow

public interface MyShowsPage {
    public val showRefreshIndicator: Flow<Boolean>
    public fun onQueryChanged(query: String)
}
