package com.thomaskioko.tvmaniac.myshows.nav

import com.arkivanov.decompose.ComponentContext
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun interface ContinueWatchingPageFactory {
    public fun create(componentContext: ComponentContext): MyShowsPage
}
