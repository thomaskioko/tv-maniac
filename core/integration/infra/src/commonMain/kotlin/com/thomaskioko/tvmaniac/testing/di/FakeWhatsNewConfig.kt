package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig

public class FakeWhatsNewConfig : WhatsNewConfig {
    private var text = ""
    private var changeLogText = ""

    override val highlights: String
        get() = text

    override val changeLog: String
        get() = changeLogText

    public fun setHighlights(highlights: String) {
        text = highlights
    }

    public fun setChangeLog(changeLog: String) {
        changeLogText = changeLog
    }
}
