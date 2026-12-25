package com.thomaskioko.tvmaniac.personsheet.presenter

public sealed interface PersonSheetAction {
    public data class ShowClicked(val showTmdbId: Long) : PersonSheetAction
    public data class MessageShown(val id: Long) : PersonSheetAction
    public data object Dismissed : PersonSheetAction
}
