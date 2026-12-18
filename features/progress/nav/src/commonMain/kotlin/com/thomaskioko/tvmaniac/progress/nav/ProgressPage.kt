package com.thomaskioko.tvmaniac.progress.nav

import kotlinx.coroutines.flow.Flow

public interface ProgressPage {
    public val showLoadingIndicator: Flow<Boolean>
}
