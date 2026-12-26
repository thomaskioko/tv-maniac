package com.thomaskioko.tvmaniac.episodetracking.nav

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun interface EpisodeTrackingFactory {
    public fun create(componentContext: ComponentContext, uiMessageManager: UiMessageManager): EpisodeTracking
}
