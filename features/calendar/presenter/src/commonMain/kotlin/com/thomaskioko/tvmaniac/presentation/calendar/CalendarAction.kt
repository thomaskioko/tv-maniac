package com.thomaskioko.tvmaniac.presentation.calendar

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem

public sealed interface CalendarAction {
    public data class EpisodeMenuItemClicked(val episodeId: Long, val item: EpisodeMenuItem) : CalendarAction
}

public data object RefreshCalendar : CalendarAction

public data object NavigateToPreviousWeek : CalendarAction

public data object NavigateToNextWeek : CalendarAction

public data class EpisodeCardClicked(val showId: Long, val episodeId: Long?) : CalendarAction

public data class MessageShown(val id: Long) : CalendarAction

public data object CalendarUpgradeClicked : CalendarAction
