package com.thomaskioko.tvmaniac.presentation.upnext

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.presentation.upnext.di.UpNextChildGraph
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.progress.nav.UpNextPageFactory
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(ProgressRoot::class)
public class DefaultUpNextPageFactory internal constructor(
    private val graphFactory: UpNextChildGraph.Factory,
) : UpNextPageFactory {

    override fun create(componentContext: ComponentContext): ProgressPage =
        graphFactory.createUpNextGraph(componentContext).upNextPresenter
}
