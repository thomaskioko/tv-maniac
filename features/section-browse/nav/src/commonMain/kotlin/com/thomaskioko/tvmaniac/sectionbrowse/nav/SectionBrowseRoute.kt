package com.thomaskioko.tvmaniac.sectionbrowse.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import kotlinx.serialization.Serializable

@Serializable
public data class SectionBrowseRoute(public val section: BrowseSection) : NavRoute
