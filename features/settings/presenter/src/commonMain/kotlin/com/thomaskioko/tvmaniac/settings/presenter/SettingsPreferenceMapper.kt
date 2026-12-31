package com.thomaskioko.tvmaniac.settings.presenter

import com.thomaskioko.tvmaniac.datastore.api.AutoBackupInterval
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterCornerStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterWidth
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsBackupInterval
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsDiscoverSection
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsEpisodeCardStyle
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsPosterCornerStyle
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsPosterWidth

internal fun PosterWidth.toSettingsPosterWidth(): SettingsPosterWidth = when (this) {
    PosterWidth.COMPACT -> SettingsPosterWidth.COMPACT
    PosterWidth.STANDARD -> SettingsPosterWidth.STANDARD
    PosterWidth.COMFORTABLE -> SettingsPosterWidth.COMFORTABLE
    PosterWidth.LARGE -> SettingsPosterWidth.LARGE
}

internal fun SettingsPosterWidth.toPosterWidth(): PosterWidth = when (this) {
    SettingsPosterWidth.COMPACT -> PosterWidth.COMPACT
    SettingsPosterWidth.STANDARD -> PosterWidth.STANDARD
    SettingsPosterWidth.COMFORTABLE -> PosterWidth.COMFORTABLE
    SettingsPosterWidth.LARGE -> PosterWidth.LARGE
}

internal fun PosterCornerStyle.toSettingsPosterCornerStyle(): SettingsPosterCornerStyle = when (this) {
    PosterCornerStyle.SHARP -> SettingsPosterCornerStyle.SHARP
    PosterCornerStyle.CLASSIC -> SettingsPosterCornerStyle.CLASSIC
    PosterCornerStyle.ROUNDED -> SettingsPosterCornerStyle.ROUNDED
    PosterCornerStyle.PILL -> SettingsPosterCornerStyle.PILL
}

internal fun SettingsPosterCornerStyle.toPosterCornerStyle(): PosterCornerStyle = when (this) {
    SettingsPosterCornerStyle.SHARP -> PosterCornerStyle.SHARP
    SettingsPosterCornerStyle.CLASSIC -> PosterCornerStyle.CLASSIC
    SettingsPosterCornerStyle.ROUNDED -> PosterCornerStyle.ROUNDED
    SettingsPosterCornerStyle.PILL -> PosterCornerStyle.PILL
}

internal fun EpisodeCardStyle.toSettingsEpisodeCardStyle(): SettingsEpisodeCardStyle = when (this) {
    EpisodeCardStyle.DETAILED -> SettingsEpisodeCardStyle.DETAILED
    EpisodeCardStyle.COMPACT -> SettingsEpisodeCardStyle.COMPACT
    EpisodeCardStyle.POSTER -> SettingsEpisodeCardStyle.POSTER
}

internal fun SettingsEpisodeCardStyle.toEpisodeCardStyle(): EpisodeCardStyle = when (this) {
    SettingsEpisodeCardStyle.DETAILED -> EpisodeCardStyle.DETAILED
    SettingsEpisodeCardStyle.COMPACT -> EpisodeCardStyle.COMPACT
    SettingsEpisodeCardStyle.POSTER -> EpisodeCardStyle.POSTER
}

internal fun AutoBackupInterval.toSettingsBackupInterval(): SettingsBackupInterval = when (this) {
    AutoBackupInterval.DAILY -> SettingsBackupInterval.DAILY
    AutoBackupInterval.WEEKLY -> SettingsBackupInterval.WEEKLY
    AutoBackupInterval.FORTNIGHTLY -> SettingsBackupInterval.FORTNIGHTLY
    AutoBackupInterval.MONTHLY -> SettingsBackupInterval.MONTHLY
}

internal fun SettingsBackupInterval.toAutoBackupInterval(): AutoBackupInterval = when (this) {
    SettingsBackupInterval.DAILY -> AutoBackupInterval.DAILY
    SettingsBackupInterval.WEEKLY -> AutoBackupInterval.WEEKLY
    SettingsBackupInterval.FORTNIGHTLY -> AutoBackupInterval.FORTNIGHTLY
    SettingsBackupInterval.MONTHLY -> AutoBackupInterval.MONTHLY
}

internal fun DiscoverSection.toSettingsDiscoverSection(): SettingsDiscoverSection = when (this) {
    DiscoverSection.START_WATCHING -> SettingsDiscoverSection.START_WATCHING
    DiscoverSection.TRENDING_TODAY -> SettingsDiscoverSection.TRENDING_TODAY
    DiscoverSection.UPCOMING -> SettingsDiscoverSection.UPCOMING
    DiscoverSection.POPULAR -> SettingsDiscoverSection.POPULAR
    DiscoverSection.TOP_RATED -> SettingsDiscoverSection.TOP_RATED
}

internal fun SettingsDiscoverSection.toDiscoverSection(): DiscoverSection = when (this) {
    SettingsDiscoverSection.START_WATCHING -> DiscoverSection.START_WATCHING
    SettingsDiscoverSection.TRENDING_TODAY -> DiscoverSection.TRENDING_TODAY
    SettingsDiscoverSection.UPCOMING -> DiscoverSection.UPCOMING
    SettingsDiscoverSection.POPULAR -> DiscoverSection.POPULAR
    SettingsDiscoverSection.TOP_RATED -> DiscoverSection.TOP_RATED
}
