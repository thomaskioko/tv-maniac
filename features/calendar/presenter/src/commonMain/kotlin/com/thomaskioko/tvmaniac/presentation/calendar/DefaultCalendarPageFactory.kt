package com.thomaskioko.tvmaniac.presentation.calendar

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.presentation.calendar.di.CalendarChildGraph
import com.thomaskioko.tvmaniac.progress.nav.CalendarPageFactory
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import dev.zacsweers.metro.ContributesBinding
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ContributesBinding(ProgressRoot::class)
public class DefaultCalendarPageFactory internal constructor(
    private val graphFactory: CalendarChildGraph.Factory,
) : CalendarPageFactory {

    override fun create(componentContext: ComponentContext): ProgressPage =
        graphFactory.createCalendarGraph(componentContext).calendarPresenter
}
