package com.thomaskioko.tvmaniac.onboarding.nav

import com.arkivanov.decompose.ComponentContext
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun interface OnboardingFactory {
    public fun create(componentContext: ComponentContext): Onboarding
}
