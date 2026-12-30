package com.thomaskioko.tvmaniac.episodedetails.presenter

public sealed interface EpisodeDetailsAction {
    public data class EpisodeSelected(val id: Long) : EpisodeDetailsAction

    public data object CheckClicked : EpisodeDetailsAction

    public data object CheckHeld : EpisodeDetailsAction

    public data object RatingClicked : EpisodeDetailsAction

    public data object ChangeDateClicked : EpisodeDetailsAction

    public data object RemoveWatchClicked : EpisodeDetailsAction

    public data object RemoveWatchConfirmed : EpisodeDetailsAction

    public data object RemoveWatchDismissed : EpisodeDetailsAction

    public data object WatchAgainClicked : EpisodeDetailsAction

    public data object ShowClicked : EpisodeDetailsAction

    public data object SeasonClicked : EpisodeDetailsAction

    public data object AdjacentSeasonClicked : EpisodeDetailsAction

    public data class PersonClicked(val id: Long) : EpisodeDetailsAction

    public data object BackClicked : EpisodeDetailsAction

    public data object RetryClicked : EpisodeDetailsAction

    public data class MessageShown(val id: Long) : EpisodeDetailsAction

    public data object PickerOpened : EpisodeDetailsAction

    public data object PickerDismissed : EpisodeDetailsAction

    public data object SeasonListOpened : EpisodeDetailsAction

    public data object SeasonListClosed : EpisodeDetailsAction

    public data class PickerSeasonSelected(val number: Long) : EpisodeDetailsAction

    public data class PickerStyleSelected(val style: EpisodePickerStyle) : EpisodeDetailsAction

    public data object PickerRetryClicked : EpisodeDetailsAction
}
