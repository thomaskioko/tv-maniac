package com.thomaskioko.tvmaniac.personsheet.nav

import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import kotlinx.serialization.Serializable

@Serializable
public data class PersonSheetRoute(
    val personId: Long,
    val showId: Long,
) : NavRoute, OverlayRoute {
    public val param: PersonSheetParam get() = PersonSheetParam(personId = personId, showId = showId)
}
