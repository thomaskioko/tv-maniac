package com.thomaskioko.tvmaniac.watchdateselection.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate

public data class WatchDateSelectionState(
    val title: String = "",
    val subtitle: String = "",
    val posterUrl: String? = null,
    val options: ImmutableList<WatchDateOptionModel> = persistentListOf(),
    val selected: WatchDateOption = WatchDateOption.JustNow,
    val confirmLabel: String = "",
    val currentWatchedAtLabel: String? = null,
    val maxSelectableDate: LocalDate,
    val error: UiMessage? = null,
)

public enum class WatchDateOption {
    JustNow,
    ReleaseDate,
    SameAsPrevious,
    Unknown,
    Picked,
}

public data class WatchDateOptionModel(
    val option: WatchDateOption,
    val label: String,
    val detail: String?,
    val isEnabled: Boolean,
)
