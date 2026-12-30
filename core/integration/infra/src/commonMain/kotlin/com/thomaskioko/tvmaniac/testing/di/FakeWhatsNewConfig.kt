package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig

public class FakeWhatsNewConfig : WhatsNewConfig {
    private var text = ""

    override val highlights: String
        get() = text

    public fun setHighlights(highlights: String) {
        text = highlights
    }
}
