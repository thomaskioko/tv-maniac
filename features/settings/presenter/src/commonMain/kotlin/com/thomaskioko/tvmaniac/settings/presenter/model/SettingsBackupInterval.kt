package com.thomaskioko.tvmaniac.settings.presenter.model

public enum class SettingsBackupInterval(public val days: Int) {
    DAILY(days = 1),
    WEEKLY(days = 7),
    FORTNIGHTLY(days = 14),
    MONTHLY(days = 30),
}
