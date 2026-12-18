package com.thomaskioko.tvmaniac.imageloading.api

import com.thomaskioko.tvmaniac.core.theme.api.ImageQuality
import kotlinx.coroutines.flow.Flow

public interface ImageQualityProvider {
    public fun getCurrentQuality(): ImageQuality
    public fun observeQuality(): Flow<ImageQuality>
}
