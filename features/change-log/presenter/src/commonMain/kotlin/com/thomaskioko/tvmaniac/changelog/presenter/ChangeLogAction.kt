package com.thomaskioko.tvmaniac.changelog.presenter

public sealed interface ChangeLogAction {
    public data object BackClicked : ChangeLogAction
}
