package com.thomaskioko.tvmaniac.startwatching.presenter

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsPage
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsRoot
import com.thomaskioko.tvmaniac.myshows.nav.StartWatchingPageFactory
import com.thomaskioko.tvmaniac.startwatching.presenter.di.StartWatchingChildGraph
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(MyShowsRoot::class)
public class DefaultStartWatchingPageFactory internal constructor(
    private val graphFactory: StartWatchingChildGraph.Factory,
) : StartWatchingPageFactory {

    override fun create(componentContext: ComponentContext): MyShowsPage =
        graphFactory.createStartWatchingGraph(componentContext).startWatchingPresenter
}
