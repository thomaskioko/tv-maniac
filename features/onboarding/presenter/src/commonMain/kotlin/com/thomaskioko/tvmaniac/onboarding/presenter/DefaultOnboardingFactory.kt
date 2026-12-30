package com.thomaskioko.tvmaniac.onboarding.presenter

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.onboarding.nav.Onboarding
import com.thomaskioko.tvmaniac.onboarding.nav.OnboardingFactory
import com.thomaskioko.tvmaniac.onboarding.presenter.di.OnboardingChildGraph
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(ActivityScope::class)
public class DefaultOnboardingFactory internal constructor(
    private val graphFactory: OnboardingChildGraph.Factory,
) : OnboardingFactory {

    override fun create(componentContext: ComponentContext): Onboarding =
        graphFactory.createOnboardingGraph(componentContext).onboardingPresenter
}
