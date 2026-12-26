package com.thomaskioko.tvmaniac.watchdateselection.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateOption
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateOptionModel
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateSelectionState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate

private val justNow = WatchDateOptionModel(WatchDateOption.JustNow, "Just now", "16 Aug 2026, 20:30", isEnabled = true)
private val airDate = WatchDateOptionModel(WatchDateOption.ReleaseDate, "Air date", "1 Apr 2022, 21:00", isEnabled = true)
private val sameAsPrevious =
    WatchDateOptionModel(WatchDateOption.SameAsPrevious, "Same time as S02E01", "15 Aug 2026, 22:10", isEnabled = true)
private val unknownDate = WatchDateOptionModel(WatchDateOption.Unknown, "Very long time ago", "I don't remember", isEnabled = true)
private val pickDate = WatchDateOptionModel(WatchDateOption.Picked, "Pick a date & time", detail = null, isEnabled = true)

internal val episodeState = WatchDateSelectionState(
    title = "When did you watch?",
    subtitle = "Slow Horses · S02E02",
    options = persistentListOf(justNow, airDate, sameAsPrevious, unknownDate, pickDate),
    confirmLabel = "Mark watched",
    maxSelectableDate = LocalDate(2026, 8, 16),
)

internal val noAirDateState = episodeState.copy(
    options = persistentListOf(justNow, airDate.copy(detail = null, isEnabled = false), unknownDate, pickDate),
)

internal val pickedDateState = episodeState.copy(
    options = episodeState.options
        .map { if (it.option == WatchDateOption.Picked) it.copy(detail = "12 Aug 2026, 19:45") else it }
        .toImmutableList(),
    selected = WatchDateOption.Picked,
)

internal val editState = episodeState.copy(
    title = "Change watched date",
    currentWatchedAtLabel = "12 Jan 2026, 20:30",
)

internal val editUnknownDateState = editState.copy(currentWatchedAtLabel = "A long time ago")

internal val seasonState = episodeState.copy(
    subtitle = "The Terminal List · 4 Episodes",
    options = persistentListOf(justNow, airDate.copy(detail = null), unknownDate, pickDate),
    confirmLabel = "Mark 4 episodes watched",
)

internal val errorState = episodeState.copy(error = UiMessage(message = "Couldn't mark as watched. Try again.", id = 1L))

internal class WatchDateSelectionPreviewProvider : PreviewParameterProvider<WatchDateSelectionState> {
    override val values: Sequence<WatchDateSelectionState> = sequenceOf(
        episodeState,
        noAirDateState,
        pickedDateState,
        editState,
        editUnknownDateState,
        seasonState,
        errorState,
    )
}
