package com.thomaskioko.tvmaniac.presentation.progress

import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeProgressPage : ProgressPage {

    private val loadingIndicatorFlow = MutableStateFlow(false)

    fun setShowLoadingIndicator(showLoadingIndicator: Boolean) {
        loadingIndicatorFlow.value = showLoadingIndicator
    }

    override val showLoadingIndicator: Flow<Boolean> = loadingIndicatorFlow.asStateFlow()
}
