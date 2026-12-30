package com.thomaskioko.tvmaniac.whatsnew.presenter

public sealed interface WhatsNewAction {
    public data object Dismissed : WhatsNewAction
}
