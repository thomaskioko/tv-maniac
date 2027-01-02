package com.thomaskioko.tvmaniac.data.upcomingshows.api

public sealed interface UpcomingList {
    public data object Next : UpcomingList
    public data class Month(val isoMonth: String) : UpcomingList
}
