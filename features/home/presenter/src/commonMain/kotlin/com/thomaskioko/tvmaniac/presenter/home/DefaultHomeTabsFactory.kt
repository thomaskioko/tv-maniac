package com.thomaskioko.tvmaniac.presenter.home

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.home.nav.HomeTabs
import com.thomaskioko.tvmaniac.home.nav.HomeTabsFactory
import com.thomaskioko.tvmaniac.presenter.home.di.HomeChildGraph
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(ActivityScope::class)
public class DefaultHomeTabsFactory internal constructor(
    private val graphFactory: HomeChildGraph.Factory,
) : HomeTabsFactory {

    override fun create(componentContext: ComponentContext): HomeTabs =
        graphFactory.createHomeGraph(componentContext).homePresenter
}
