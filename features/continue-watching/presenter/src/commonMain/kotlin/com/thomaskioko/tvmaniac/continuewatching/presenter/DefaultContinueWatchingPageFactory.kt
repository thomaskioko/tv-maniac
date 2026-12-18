package com.thomaskioko.tvmaniac.continuewatching.presenter

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.continuewatching.presenter.di.ContinueWatchingChildGraph
import com.thomaskioko.tvmaniac.myshows.nav.ContinueWatchingPageFactory
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsPage
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsRoot
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(MyShowsRoot::class)
public class DefaultContinueWatchingPageFactory internal constructor(
    private val graphFactory: ContinueWatchingChildGraph.Factory,
) : ContinueWatchingPageFactory {

    override fun create(componentContext: ComponentContext): MyShowsPage =
        graphFactory.createContinueWatchingGraph(componentContext).continueWatchingPresenter
}
