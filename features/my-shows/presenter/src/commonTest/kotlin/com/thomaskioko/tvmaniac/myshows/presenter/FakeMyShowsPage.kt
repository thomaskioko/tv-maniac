package com.thomaskioko.tvmaniac.myshows.presenter

import com.thomaskioko.tvmaniac.myshows.nav.MyShowsPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeMyShowsPage : MyShowsPage {

    private val refreshIndicatorFlow = MutableStateFlow(false)
    private val receivedQueries = mutableListOf<String>()

    fun setShowRefreshIndicator(showRefreshIndicator: Boolean) {
        refreshIndicatorFlow.value = showRefreshIndicator
    }

    fun getReceivedQueries(): List<String> = receivedQueries.toList()

    override val showRefreshIndicator: Flow<Boolean> = refreshIndicatorFlow.asStateFlow()

    override fun onQueryChanged(query: String) {
        receivedQueries += query
    }
}
