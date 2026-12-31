package com.thomaskioko.tvmaniac.appconfig

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultWhatsNewConfig(
    @WhatsNewTextOverride textOverride: String? = null,
    @ChangeLogTextOverride changeLogOverride: String? = null,
) : WhatsNewConfig {
    override val highlights: String = textOverride ?: BuildConfig.WHATS_NEW
    override val changeLog: String = changeLogOverride ?: BuildConfig.CHANGE_LOG
}
