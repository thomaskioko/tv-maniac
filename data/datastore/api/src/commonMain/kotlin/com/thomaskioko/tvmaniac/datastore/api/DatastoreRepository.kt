package com.thomaskioko.tvmaniac.datastore.api

import kotlinx.coroutines.flow.Flow

public interface DatastoreRepository {
    /**
     * Saves the application's theme preference.
     *
     * @param appTheme The [AppTheme] to be saved, which can be one of LIGHT_THEME, DARK_THEME, or SYSTEM_THEME.
     */
    public fun saveTheme(appTheme: AppTheme)

    /**
     * Observes changes to the application's theme preference stored in the datastore.
     *
     * @return A Flow emitting the current [AppTheme], which can be LIGHT_THEME, DARK_THEME, or SYSTEM_THEME.
     */
    public fun observeTheme(): Flow<AppTheme>

    /**
     * Saves the user's preferred language.
     *
     * @param languageCode The ISO 639-1 language code (e.g., "en", "fr", "de").
     */
    public suspend fun saveLanguage(languageCode: String)

    /**
     * Observes the user's preferred language.
     *
     * @return A Flow of the user's preferred language code.
     */
    public fun observeLanguage(): Flow<String>

    /**
     * Saves the user's preferred list style for the watchlist.
     *
     * @param listStyle The [ListStyle] to be saved (GRID or LIST).
     */
    public suspend fun saveListStyle(listStyle: ListStyle)

    /**
     * Observes the user's preferred list style for the watchlist.
     *
     * @return A Flow of the user's preferred [ListStyle], defaulting to GRID.
     */
    public fun observeListStyle(): Flow<ListStyle>

    /**
     * Saves the user's preferred list style for the cast of a show.
     *
     * @param listStyle The [ListStyle] to be saved (GRID or LIST).
     */
    public suspend fun saveCastListStyle(listStyle: ListStyle)

    /**
     * Observes the user's preferred list style for the cast of a show.
     *
     * @return A Flow of the user's preferred [ListStyle], defaulting to GRID.
     */
    public fun observeCastListStyle(): Flow<ListStyle>

    public suspend fun saveEpisodeCardStyle(style: EpisodeCardStyle)

    public fun observeEpisodeCardStyle(): Flow<EpisodeCardStyle>

    /**
     * Saves the user's preferred image quality setting.
     *
     * @param quality The [ImageQuality] to be saved (HIGH, MEDIUM, or LOW).
     */
    public suspend fun saveImageQuality(quality: ImageQuality)

    /**
     * Observes the user's preferred image quality setting.
     *
     * @return A Flow of the current [ImageQuality], defaulting to MEDIUM.
     */
    public fun observeImageQuality(): Flow<ImageQuality>

    /**
     * Saves the user's preference for opening trailers in the YouTube app.
     *
     * @param enabled Whether trailers should open in the YouTube app.
     */
    public suspend fun saveOpenTrailersInYoutube(enabled: Boolean)

    /**
     * Observes the user's preference for opening trailers in the YouTube app.
     *
     * @return A Flow of Boolean, true if trailers should open in YouTube app, false otherwise.
     */
    public fun observeOpenTrailersInYoutube(): Flow<Boolean>

    /**
     * Saves the user's preference for including Season 0 (Specials) when marking seasons as watched.
     *
     * @param includeSpecials Whether to include Specials episodes when marking seasons.
     */
    public suspend fun saveIncludeSpecials(includeSpecials: Boolean)

    /**
     * Observes the user's preference for including Specials when marking seasons as watched.
     *
     * @return A Flow of Boolean, true if Specials should be included, false otherwise. Defaults to false.
     */
    public fun observeIncludeSpecials(): Flow<Boolean>

    /**
     * Gets the user's preference for including Specials when marking seasons as watched.
     *
     * @return Boolean, true if Specials should be included, false otherwise. Defaults to false.
     */
    public suspend fun getIncludeSpecials(): Boolean

    /**
     * Saves the last logged-in Trakt user ID (slug).
     * Used to detect user switches on re-login and prevent data leakage between accounts.
     *
     * @param userId The Trakt user slug, or null to clear.
     */
    public suspend fun saveLastTraktUserId(userId: String?)

    /**
     * Gets the last logged-in Trakt user ID (slug).
     *
     * @return The stored user slug, or null if none.
     */
    public suspend fun getLastTraktUserId(): String?

    /**
     * Saves the user's preference for background sync.
     *
     * @param enabled Whether background sync is enabled.
     */
    public suspend fun setBackgroundSyncEnabled(enabled: Boolean)

    /**
     * Observes the user's preference for background sync.
     *
     * @return A Flow of Boolean, true if background sync is enabled, false otherwise. Defaults to true.
     */
    public fun observeBackgroundSyncEnabled(): Flow<Boolean>

    /**
     * Saves the timestamp of the last successful background sync.
     *
     * @param timestamp The epoch milliseconds of the last sync.
     */
    /**
     * Saves whether a backup should be written on a schedule.
     *
     * @param enabled true to run an automatic backup, false to stop.
     */
    public suspend fun setAutoBackupEnabled(enabled: Boolean)

    /**
     * Observes whether a backup is written on a schedule. Defaults to false.
     */
    public fun observeAutoBackupEnabled(): Flow<Boolean>

    /**
     * Saves how often an automatic backup runs.
     */
    public suspend fun saveAutoBackupInterval(interval: AutoBackupInterval)

    /**
     * Observes how often an automatic backup runs. Defaults to [AutoBackupInterval.Default].
     */
    public fun observeAutoBackupInterval(): Flow<AutoBackupInterval>

    /**
     * Saves the folder backups are written to, or null once it stops working and the user has to
     * pick a new one.
     */
    public suspend fun saveBackupFolder(folder: String?)

    /**
     * Observes the folder backups are written to, or null when none has been chosen.
     */
    public fun observeBackupFolder(): Flow<String?>

    /**
     * Reads the folder backups are written to, for callers that cannot observe.
     */
    public suspend fun getBackupFolder(): String?

    /**
     * Saves the name backups are written under.
     */
    public suspend fun saveBackupFileName(fileName: String)

    /**
     * Observes the name backups are written under. Defaults to [BackupFileName.Default].
     */
    public fun observeBackupFileName(): Flow<String>

    /**
     * Reads the name backups are written under, for callers that cannot observe.
     */
    public suspend fun getBackupFileName(): String

    public suspend fun setLastSyncTimestamp(timestamp: Long)

    /**
     * Observes the timestamp of the last successful background sync.
     *
     * @return A Flow of the timestamp in epoch milliseconds, or null if never synced.
     */
    public fun observeLastSyncTimestamp(): Flow<Long?>

    /**
     * Saves the user's preference for episode notifications.
     *
     * @param enabled Whether episode notifications are enabled.
     */
    public suspend fun setEpisodeNotificationsEnabled(enabled: Boolean)

    /**
     * Observes the user's preference for episode notifications.
     *
     * @return A Flow of Boolean, true if episode notifications are enabled, false otherwise. Defaults to false.
     */
    public fun observeEpisodeNotificationsEnabled(): Flow<Boolean>

    /**
     * Gets the user's preference for episode notifications.
     *
     * @return Boolean, true if episode notifications are enabled, false otherwise. Defaults to false.
     */
    public suspend fun getEpisodeNotificationsEnabled(): Boolean

    /**
     * Saves whether the notification permission has been asked.
     * Used to ensure we only prompt once on first launch.
     *
     * @param asked Whether the permission has been asked.
     */
    public suspend fun setNotificationPermissionAsked(asked: Boolean)

    /**
     * Observes whether the notification permission has been asked.
     *
     * @return A Flow of Boolean, true if permission has been asked, false otherwise. Defaults to false.
     */
    public fun observeNotificationPermissionAsked(): Flow<Boolean>

    /**
     * Gets whether the notification permission has been asked.
     *
     * @return Boolean, true if permission has been asked, false otherwise. Defaults to false.
     */
    public suspend fun getNotificationPermissionAsked(): Boolean

    /**
     * Sets whether to show the notification rationale dialog.
     *
     * @param show Whether to show the rationale dialog.
     */
    public suspend fun setShowNotificationRationale(show: Boolean)

    /**
     * Observes whether to show the notification rationale dialog.
     *
     * @return A Flow of Boolean, true if rationale should be shown.
     */
    public fun observeShowNotificationRationale(): Flow<Boolean>

    /**
     * Sets whether to request the system notification permission.
     *
     * @param request Whether to request the permission.
     */
    public suspend fun setRequestNotificationPermission(request: Boolean)

    /**
     * Observes whether to request the system notification permission.
     *
     * @return A Flow of Boolean, true if permission should be requested.
     */
    public fun observeRequestNotificationPermission(): Flow<Boolean>

    /**
     * Saves the user's preferred library sort option.
     *
     * @param sortOption The sort option name (e.g., "LAST_WATCHED", "ALPHABETICAL").
     */
    public suspend fun saveLibrarySortOption(sortOption: String)

    /**
     * Observes the user's preferred library sort option.
     *
     * @return A Flow of the sort option name, defaulting to "ADDED_DESC".
     */
    public fun observeLibrarySortOption(): Flow<String>

    /**
     * Saves the user's preferred Up Next sort option.
     *
     * @param sortOption The sort option name (e.g., "LAST_WATCHED", "AIR_DATE").
     */
    public suspend fun saveUpNextSortOption(sortOption: String)

    /**
     * Observes the user's preferred Up Next sort option.
     *
     * @return A Flow of the sort option name, defaulting to "LAST_WATCHED".
     */
    public fun observeUpNextSortOption(): Flow<String>

    /**
     * Saves the user's preferred watchlist sort option.
     *
     * @param sortOption The sort option name (e.g., "ADDED_DESC", "TITLE_ASC").
     */
    public suspend fun saveWatchlistSortOption(sortOption: String)

    /**
     * Observes the user's preferred watchlist sort option.
     *
     * @return A Flow of the sort option name, defaulting to "ADDED_DESC".
     */
    public fun observeWatchlistSortOption(): Flow<String>

    public suspend fun setLastUpNextSyncTimestamp(timestamp: Long)

    public fun observeLastUpNextSyncTimestamp(): Flow<Long?>

    public suspend fun setLastTokenRefreshTimestamp(timestamp: Long)

    public fun observeLastTokenRefreshTimestamp(): Flow<Long?>

    /**
     * Saves the user's preferred genre show category.
     *
     * @param category The category name (e.g., "POPULAR", "TRENDING").
     */
    public suspend fun saveGenreShowCategory(category: String)

    /**
     * Gets the user's preferred genre show category.
     *
     * @return The category name, defaulting to "POPULAR".
     */
    public suspend fun getGenreShowCategory(): String

    /**
     * Observes the user's preferred genre show category.
     *
     * @return A Flow of the category name, defaulting to "POPULAR".
     */
    public fun observeGenreShowCategory(): Flow<String>

    /**
     * Saves the user's preference for crash reporting.
     *
     * @param enabled Whether crash reporting is enabled.
     */
    public suspend fun setCrashReportingEnabled(enabled: Boolean)

    /**
     * Observes the user's preference for crash reporting.
     *
     * @return A Flow of Boolean, true if crash reporting is enabled, false otherwise. Defaults to true.
     */
    public fun observeCrashReportingEnabled(): Flow<Boolean>

    /**
     * Saves the user's choice to share app usage data.
     *
     * @param enabled Whether the user agreed to share app usage data.
     */
    public suspend fun setUsageSharingEnabled(enabled: Boolean)

    /**
     * Observes the user's choice to share app usage data.
     *
     * @return A Flow of Boolean, true if the user agreed, false otherwise. Defaults to false.
     */
    public fun observeUsageSharingEnabled(): Flow<Boolean>

    /**
     * Saves whether the user has finished onboarding.
     *
     * @param completed Whether onboarding is finished.
     */
    public suspend fun setOnboardingCompleted(completed: Boolean)

    /**
     * Observes whether the user has finished onboarding.
     *
     * @return A Flow of Boolean, true if onboarding is finished, false otherwise. Defaults to false.
     */
    public fun observeOnboardingCompleted(): Flow<Boolean>

    /**
     * Gets whether the user has finished onboarding.
     *
     * @return Boolean, true if onboarding is finished, false otherwise. Defaults to false.
     */
    public suspend fun getOnboardingCompleted(): Boolean

    /**
     * Saves whether the hidden debug menu has been unlocked.
     *
     * @param enabled Whether the debug menu is unlocked.
     */
    public suspend fun setDebugMenuEnabled(enabled: Boolean)

    /**
     * Observes whether the hidden debug menu has been unlocked.
     *
     * @return A Flow of Boolean, true once the debug menu has been unlocked. Defaults to false.
     */
    public fun observeDebugMenuEnabled(): Flow<Boolean>

    public suspend fun saveAccountType(override: String?)

    public fun observeAccountType(): Flow<String?>

    /**
     * Saves whether haptic feedback fires on supported interactions.
     *
     * @param enabled Whether haptic feedback is enabled.
     */
    public suspend fun saveHapticFeedbackEnabled(enabled: Boolean)

    /**
     * Observes whether haptic feedback fires on supported interactions.
     *
     * @return A Flow of Boolean, true if haptic feedback is enabled. Defaults to true.
     */
    public fun observeHapticFeedbackEnabled(): Flow<Boolean>

    /**
     * Saves the order in which seasons are listed on the show details page.
     *
     * @param sortOrder Whether the oldest or newest season is listed first.
     */
    public suspend fun saveSeasonSortOrder(sortOrder: SeasonSortOrder)

    /**
     * Observes the order in which seasons are listed on the show details page.
     *
     * @return A Flow of SeasonSortOrder. Defaults to [SeasonSortOrder.OLDEST_FIRST].
     */
    public fun observeSeasonSortOrder(): Flow<SeasonSortOrder>

    /**
     * Saves whether unwatched episode still images are blurred to avoid spoilers.
     *
     * @param enabled Whether unwatched episode images are blurred.
     */
    public suspend fun saveBlurUnwatchedEpisodeImages(enabled: Boolean)

    /**
     * Observes whether unwatched episode still images are blurred to avoid spoilers.
     *
     * @return A Flow of Boolean, true if unwatched episode images are blurred. Defaults to false.
     */
    public fun observeBlurUnwatchedEpisodeImages(): Flow<Boolean>

    /**
     * Saves whether the image at the top of a show moves slowly.
     *
     * @param enabled Whether the viewer chose movement of the header image.
     */
    public suspend fun saveHeaderMotionEnabled(enabled: Boolean)

    /**
     * Observes whether the image at the top of a show moves slowly.
     *
     * @return A Flow of Boolean, true if the viewer chose movement. Device animations that are off still stop it. Defaults to true.
     */
    public fun observeHeaderMotionEnabled(): Flow<Boolean>

    /**
     * Saves the Discover sections hidden from the Discover screen.
     *
     * @param sections Sections the user has chosen to hide.
     */
    public suspend fun saveHiddenDiscoverSections(sections: Set<DiscoverSection>)

    /**
     * Observes the Discover sections hidden from the Discover screen.
     *
     * @return A Flow of hidden sections. Defaults to an empty set. Unknown stored names are ignored.
     */
    public fun observeHiddenDiscoverSections(): Flow<Set<DiscoverSection>>

    /**
     * Atomically shows or hides a single Discover section within one write transaction.
     *
     * @param section Section whose visibility changes.
     * @param visible Whether the section is shown; false hides it.
     */
    public suspend fun updateDiscoverSectionVisibility(section: DiscoverSection, visible: Boolean)

    /**
     * Saves the app font size as a percentage of the default.
     *
     * @param percent The scale percentage, clamped into 85 to 130 on read.
     */
    public suspend fun saveFontSizePercent(percent: Int)

    /**
     * Observes the app font size percentage.
     *
     * @return A Flow of the scale percentage, defaulting to 100 and clamped into 85 to 130.
     */
    public fun observeFontSizePercent(): Flow<Int>

    /**
     * Saves the size preset for portrait poster cards, applied to every poster across the app.
     *
     * @param width Poster size preset.
     */
    public suspend fun savePosterWidth(width: PosterWidth)

    /**
     * Observes the size preset for portrait poster cards.
     *
     * @return A Flow of [PosterWidth]. Defaults to [PosterWidth.STANDARD]; unknown stored names fall back to the default.
     */
    public fun observePosterWidth(): Flow<PosterWidth>

    /**
     * Saves the size preset for landscape (16:9 backdrop) cards.
     *
     * @param width Landscape card size preset.
     */
    public suspend fun saveLandscapeWidth(width: PosterWidth)

    /**
     * Observes the size preset for landscape (16:9 backdrop) cards.
     *
     * @return A Flow of [PosterWidth]. Defaults to [PosterWidth.STANDARD]; unknown stored names fall back to the default.
     */
    public fun observeLandscapeWidth(): Flow<PosterWidth>

    /**
     * Saves the corner style applied to every poster.
     *
     * @param style Corner style preset.
     */
    public suspend fun savePosterCornerStyle(style: PosterCornerStyle)

    /**
     * Observes the corner style applied to every poster.
     *
     * @return A Flow of [PosterCornerStyle]. Defaults to [PosterCornerStyle.SHARP]; unknown stored names fall back to the default.
     */
    public fun observePosterCornerStyle(): Flow<PosterCornerStyle>

    public suspend fun saveWidgetTheme(appTheme: AppTheme?)

    public fun observeWidgetTheme(): Flow<AppTheme?>

    /**
     * Saves whether the rating sheet opens after an episode is marked watched.
     *
     * @param enabled Whether the rating prompt is enabled.
     */
    public suspend fun saveQuickRateEnabled(enabled: Boolean)

    /**
     * Observes whether the rating sheet opens after an episode is marked watched.
     *
     * @return A Flow of Boolean, true if the rating prompt is enabled. Defaults to false.
     */
    public fun observeQuickRateEnabled(): Flow<Boolean>

    /**
     * Saves whether the watch date sheet opens before a watch is recorded.
     *
     * @param enabled Whether custom watch date entry is enabled.
     */
    public suspend fun saveCustomWatchDateEnabled(enabled: Boolean)

    /**
     * Observes whether the watch date sheet opens before a watch is recorded.
     *
     * @return A Flow of Boolean, true if custom watch date entry is enabled. Defaults to false.
     */
    public fun observeCustomWatchDateEnabled(): Flow<Boolean>

    /**
     * Saves whether a show can be marked watched more than once.
     *
     * @param enabled Whether more than one play is allowed.
     */
    public suspend fun saveMultiplePlaysEnabled(enabled: Boolean)

    /**
     * Observes whether a show can be marked watched more than once.
     *
     * @return A Flow of Boolean, true when more than one play is allowed. Defaults to true.
     */
    public fun observeMultiplePlaysEnabled(): Flow<Boolean>

    /**
     * Saves the What's New highlights that the viewer has seen. Replaces the saved ones.
     *
     * @param highlights The whole line of each highlight.
     */
    public suspend fun saveSeenHighlights(highlights: Set<String>)

    /**
     * Observes the What's New highlights that the viewer has seen.
     *
     * @return A Flow of the saved lines. Null when nothing was ever saved: a new install, or the first start of a
     * build with What's New. An empty set when a build with What's New has started before and had no highlights.
     */
    public fun observeSeenHighlights(): Flow<Set<String>?>

    /**
     * Saves whether What's New shows once after an update.
     *
     * @param enabled Whether What's New shows.
     */
    public suspend fun saveWhatsNewEnabled(enabled: Boolean)

    /**
     * Observes whether What's New shows once after an update.
     *
     * @return A Flow of Boolean, true if What's New shows. Defaults to true.
     */
    public fun observeWhatsNewEnabled(): Flow<Boolean>
}
