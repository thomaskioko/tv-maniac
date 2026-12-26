package com.thomaskioko.tvmaniac.episodetracking.presenter

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTracking
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.presenter.di.EpisodeTrackingChildGraph
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(ActivityScope::class)
public class DefaultEpisodeTrackingFactory internal constructor(
    private val graphFactory: EpisodeTrackingChildGraph.Factory,
) : EpisodeTrackingFactory {

    override fun create(componentContext: ComponentContext, uiMessageManager: UiMessageManager): EpisodeTracking =
        graphFactory.createEpisodeTrackingGraph(componentContext).episodeTrackingFactory.create(uiMessageManager)
}
