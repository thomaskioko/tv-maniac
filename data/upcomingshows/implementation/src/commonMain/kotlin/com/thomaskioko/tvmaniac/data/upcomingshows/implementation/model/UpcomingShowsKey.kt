package com.thomaskioko.tvmaniac.data.upcomingshows.implementation.model

import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList

internal data class UpcomingShowsKey(
    val list: UpcomingList,
    val page: Long = 1L,
)
