package com.thomaskioko.root.model

import com.thomaskioko.tvmaniac.core.theme.api.Theme
import kotlinx.serialization.Serializable

@Serializable
public data class AppUiState(
    val isFetching: Boolean = true,
    val appTheme: Theme = Theme.SYSTEM_THEME,
    val hapticFeedbackEnabled: Boolean = true,
    val blurImage: Boolean = false,
    val headerMotionEnabled: Boolean = true,
    val fontSizePercent: Int = 100,
    val posterWidthScale: Float = 1f,
    val landscapeWidthScale: Float = 1f,
    val posterCornerRadius: Float = 0f,
)
