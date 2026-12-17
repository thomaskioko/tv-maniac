package com.thomaskioko.tvmaniac.settings.presenter

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.theme.api.ImageQuality
import com.thomaskioko.tvmaniac.datastore.api.AutoBackupInterval
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.api.PosterCornerStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterWidth

public sealed interface SettingsActions

public data class ThemeSelected(
    val theme: ThemeModel,
) : SettingsActions

public data object BackClicked : SettingsActions

public data object UpgradeToPremiumClicked : SettingsActions

public data class OpenSettingsPage(
    val page: SettingsPage,
) : SettingsActions

public data object ShowLogoutDialog : SettingsActions

public data object DismissLogoutDialog : SettingsActions

public data object AccountLogoutClicked : SettingsActions

public data class AccountLoginClicked(val provider: SyncProviderSource) : SettingsActions

public data class SwitchProviderClicked(val provider: SyncProviderSource) : SettingsActions

public data object ConfirmSwitchDiscard : SettingsActions

public data object DismissSwitchDialog : SettingsActions

public data class ImageQualitySelected(
    val quality: ImageQuality,
) : SettingsActions

public data class YoutubeToggled(
    val enabled: Boolean,
) : SettingsActions

public data object VersionClicked : SettingsActions

public data class IncludeSpecialsToggled(
    val enabled: Boolean,
) : SettingsActions

public data class QuickRateToggled(
    val enabled: Boolean,
) : SettingsActions

public data class CustomWatchDateToggled(
    val enabled: Boolean,
) : SettingsActions

public data class MultiplePlaysToggled(
    val enabled: Boolean,
) : SettingsActions

public data class BackgroundSyncToggled(
    val enabled: Boolean,
) : SettingsActions

public data class EpisodeNotificationsToggled(
    val enabled: Boolean,
) : SettingsActions

public data class CrashReportingToggled(
    val enabled: Boolean,
) : SettingsActions

public data class HapticFeedbackToggled(
    val enabled: Boolean,
) : SettingsActions

public data class SeasonOrderToggled(
    val enabled: Boolean,
) : SettingsActions

public data class BlurUnwatchedToggled(
    val enabled: Boolean,
) : SettingsActions

public data class DiscoverSectionToggled(
    val section: DiscoverSection,
    val visible: Boolean,
) : SettingsActions

public data class FontSizeChanged(
    val percent: Int,
) : SettingsActions

public data class PosterWidthSelected(
    val width: PosterWidth,
) : SettingsActions

public data class LandscapeWidthSelected(
    val width: PosterWidth,
) : SettingsActions

public data class PosterCornerStyleSelected(
    val style: PosterCornerStyle,
) : SettingsActions

public data object PosterStyleReset : SettingsActions

public data class WidgetThemeSelected(
    val theme: ThemeModel?,
) : SettingsActions

public data class SettingsMessageShown(val id: Long) : SettingsActions

public data object BackupExportClicked : SettingsActions

public data class BackupDestinationSelected(
    val location: String,
) : SettingsActions

public data object BackupDestinationCancelled : SettingsActions

public data object BackupImportClicked : SettingsActions

public data object BackupImportConfirmed : SettingsActions

public data object BackupImportConfirmedWithAccount : SettingsActions

public data object BackupImportCancelled : SettingsActions

public data class BackupSourceSelected(
    public val location: String,
) : SettingsActions

public data object BackupSourceCancelled : SettingsActions

public data object BackupSummaryDismissed : SettingsActions

public data class AutoBackupToggled(
    val enabled: Boolean,
) : SettingsActions

public data class AutoBackupScheduleSelected(
    val interval: AutoBackupInterval,
) : SettingsActions

public data object AutoBackupLocationClicked : SettingsActions

public data class BackupFileNameChanged(
    val name: String,
) : SettingsActions

public data object BackupNowClicked : SettingsActions
