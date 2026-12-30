package com.thomaskioko.tvmaniac.whatsnew.presenter

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class WhatsNewState(
    val title: String = "",
    val version: String = "",
    val highlights: ImmutableList<WhatsNewHighlight> = persistentListOf(),
    val continueLabel: String = "",
    val settingsHint: String = "",
    val closeLabel: String = "",
)

public data class WhatsNewHighlight(
    val title: String,
    val subtitle: String,
)
