package com.thomaskioko.tvmaniac.discover.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage

public data class DiscoverViewState(
    val isRefreshing: Boolean = false,
    val isLoading: Boolean = false,
    val isEmpty: Boolean = false,
    val loadError: String? = null,
    val message: UiMessage? = null,
) {
    val showError: Boolean
        get() = loadError != null

    public companion object {
        public val Empty: DiscoverViewState = DiscoverViewState()
    }
}
