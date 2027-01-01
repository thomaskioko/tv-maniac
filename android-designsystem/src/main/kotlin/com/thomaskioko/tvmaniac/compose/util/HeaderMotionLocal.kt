package com.thomaskioko.tvmaniac.compose.util

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

public val LocalHeaderMotionEnabled: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf {
    true
}
