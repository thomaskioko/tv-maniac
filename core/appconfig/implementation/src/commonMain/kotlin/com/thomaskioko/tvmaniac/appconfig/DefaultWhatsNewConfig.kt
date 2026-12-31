package com.thomaskioko.tvmaniac.appconfig

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultWhatsNewConfig : WhatsNewConfig {
    override val highlights: String = BuildConfig.WHATS_NEW
}
