package com.thomaskioko.tvmaniac.episodetracking.presenter

public data class MarkConfirmationState(
    val title: String = "",
    val message: String = "",
    val confirmLabel: String = "",
    val cancelLabel: String = "",
    val isLoading: Boolean = false,
    val isConfirmEnabled: Boolean = false,
)
