package com.thomaskioko.tvmaniac.presentation.upcoming

public sealed interface UpcomingAction

public data class UpcomingShowClicked(val showId: Long) : UpcomingAction
