package com.thomaskioko.tvmaniac.presentation.upcoming

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.presentation.upcoming.di.UpcomingChildGraph
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.progress.nav.UpcomingPageFactory
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(ProgressRoot::class)
public class DefaultUpcomingPageFactory internal constructor(
    private val graphFactory: UpcomingChildGraph.Factory,
) : UpcomingPageFactory {

    override fun create(componentContext: ComponentContext): ProgressPage =
        graphFactory.createUpcomingGraph(componentContext).upcomingPresenter
}
