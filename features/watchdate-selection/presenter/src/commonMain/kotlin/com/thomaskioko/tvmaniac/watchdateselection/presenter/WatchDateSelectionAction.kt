package com.thomaskioko.tvmaniac.watchdateselection.presenter

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

public sealed interface WatchDateSelectionAction {
    public data class OptionSelected(val option: WatchDateOption) : WatchDateSelectionAction
    public data class DatePicked(val date: LocalDate, val time: LocalTime) : WatchDateSelectionAction
    public data object Confirmed : WatchDateSelectionAction
    public data object Dismissed : WatchDateSelectionAction
    public data class MessageShown(val id: Long) : WatchDateSelectionAction
}
