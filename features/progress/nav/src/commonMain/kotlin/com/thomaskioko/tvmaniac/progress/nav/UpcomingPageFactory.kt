package com.thomaskioko.tvmaniac.progress.nav

import com.arkivanov.decompose.ComponentContext
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun interface UpcomingPageFactory {
    public fun create(componentContext: ComponentContext): ProgressPage
}
