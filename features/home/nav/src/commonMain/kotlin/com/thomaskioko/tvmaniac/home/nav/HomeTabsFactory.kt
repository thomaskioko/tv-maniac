package com.thomaskioko.tvmaniac.home.nav

import com.arkivanov.decompose.ComponentContext
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun interface HomeTabsFactory {
    public fun create(componentContext: ComponentContext): HomeTabs
}
