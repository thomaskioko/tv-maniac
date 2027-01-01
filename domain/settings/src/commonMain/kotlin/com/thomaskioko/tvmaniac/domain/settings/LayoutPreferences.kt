package com.thomaskioko.tvmaniac.domain.settings

import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterCornerStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterWidth
import com.thomaskioko.tvmaniac.datastore.api.SeasonSortOrder
import kotlinx.coroutines.flow.Flow

public data class LayoutPreferences(
    val hapticFeedbackEnabled: Boolean,
    val seasonSortOrder: SeasonSortOrder,
    val blurImage: Boolean,
    val hiddenDiscoverSections: Set<DiscoverSection>,
    val fontSizePercent: Int,
    val posterWidth: PosterWidth,
    val landscapeWidth: PosterWidth,
    val posterCornerStyle: PosterCornerStyle,
    val episodeCardStyle: EpisodeCardStyle,
    val headerMotionEnabled: Boolean = true,
)

internal fun DatastoreRepository.observeLayoutPreferences(): Flow<LayoutPreferences> =
    combine(
        observeHapticFeedbackEnabled(),
        observeSeasonSortOrder(),
        observeBlurUnwatchedEpisodeImages(),
        observeHiddenDiscoverSections(),
        observeFontSizePercent(),
        observePosterWidth(),
        observeLandscapeWidth(),
        observePosterCornerStyle(),
        observeEpisodeCardStyle(),
        observeHeaderMotionEnabled(),
    ) { hapticFeedbackEnabled, seasonSortOrder, blurImage, hiddenDiscoverSections, fontSizePercent, posterWidth, landscapeWidth, posterCornerStyle, episodeCardStyle, headerMotionEnabled ->
        LayoutPreferences(
            hapticFeedbackEnabled = hapticFeedbackEnabled,
            seasonSortOrder = seasonSortOrder,
            blurImage = blurImage,
            hiddenDiscoverSections = hiddenDiscoverSections,
            fontSizePercent = fontSizePercent,
            posterWidth = posterWidth,
            landscapeWidth = landscapeWidth,
            posterCornerStyle = posterCornerStyle,
            episodeCardStyle = episodeCardStyle,
            headerMotionEnabled = headerMotionEnabled,
        )
    }
