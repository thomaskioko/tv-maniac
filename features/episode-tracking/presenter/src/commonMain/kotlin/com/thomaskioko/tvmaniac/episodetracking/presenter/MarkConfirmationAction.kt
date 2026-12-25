package com.thomaskioko.tvmaniac.episodetracking.presenter

public sealed interface MarkConfirmationAction {
    public data object Confirmed : MarkConfirmationAction

    public data object Dismissed : MarkConfirmationAction

    public data class MessageShown(val id: Long) : MarkConfirmationAction
}
