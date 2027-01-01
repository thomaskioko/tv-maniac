package com.thomaskioko.tvmaniac.datastore.implementation

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.thomaskioko.tvmaniac.core.base.AppPreferencesDataStore
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.AutoBackupInterval
import com.thomaskioko.tvmaniac.datastore.api.BackupFileName
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.api.ImageQuality
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterCornerStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterWidth
import com.thomaskioko.tvmaniac.datastore.api.SeasonSortOrder
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultDatastoreRepository(
    @IoCoroutineScope private val coroutineScope: CoroutineScope,
    @AppPreferencesDataStore private val dataStore: DataStore<Preferences>,
) : DatastoreRepository {

    override fun saveTheme(appTheme: AppTheme) {
        coroutineScope.launch {
            dataStore.edit { preferences -> preferences[KEY_THEME] = appTheme.name }
        }
    }

    override fun observeTheme(): Flow<AppTheme> =
        dataStore.data.map { preferences ->
            preferences[KEY_THEME].toAppTheme() ?: AppTheme.SYSTEM_THEME
        }

    override suspend fun saveLanguage(languageCode: String) {
        dataStore.edit { preferences ->
            preferences[KEY_LANGUAGE] = languageCode
        }
    }

    override fun observeLanguage(): Flow<String> =
        dataStore.data.map { preferences ->
            preferences[KEY_LANGUAGE] ?: "en"
        }

    override suspend fun saveListStyle(listStyle: ListStyle) {
        dataStore.edit { preferences ->
            preferences[KEY_LIST_STYLE] = listStyle.name
        }
    }

    override fun observeListStyle(): Flow<ListStyle> =
        dataStore.data.map { preferences ->
            ListStyle.entries.find { it.name == preferences[KEY_LIST_STYLE] } ?: ListStyle.GRID
        }

    override suspend fun saveCastListStyle(listStyle: ListStyle) {
        dataStore.edit { preferences ->
            preferences[KEY_CAST_LIST_STYLE] = listStyle.name
        }
    }

    override fun observeCastListStyle(): Flow<ListStyle> =
        dataStore.data.map { preferences ->
            ListStyle.entries.find { it.name == preferences[KEY_CAST_LIST_STYLE] } ?: ListStyle.GRID
        }

    override suspend fun saveEpisodeCardStyle(style: EpisodeCardStyle) {
        dataStore.edit { preferences ->
            preferences[KEY_EPISODE_CARD_STYLE] = style.name
        }
    }

    override fun observeEpisodeCardStyle(): Flow<EpisodeCardStyle> =
        dataStore.data.map { preferences ->
            EpisodeCardStyle.entries.find { it.name == preferences[KEY_EPISODE_CARD_STYLE] } ?: EpisodeCardStyle.DETAILED
        }

    override suspend fun saveImageQuality(quality: ImageQuality) {
        dataStore.edit { preferences ->
            preferences[KEY_IMAGE_QUALITY] = quality.name
        }
    }

    override fun observeImageQuality(): Flow<ImageQuality> =
        dataStore.data.map { preferences ->
            when (preferences[KEY_IMAGE_QUALITY]) {
                ImageQuality.AUTO.name -> ImageQuality.AUTO
                ImageQuality.HIGH.name -> ImageQuality.HIGH
                ImageQuality.MEDIUM.name -> ImageQuality.MEDIUM
                ImageQuality.LOW.name -> ImageQuality.LOW
                else -> ImageQuality.AUTO
            }
        }

    override suspend fun saveOpenTrailersInYoutube(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_OPEN_TRAILERS_IN_YOUTUBE] = enabled
        }
    }

    override fun observeOpenTrailersInYoutube(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_OPEN_TRAILERS_IN_YOUTUBE] ?: false
        }

    override suspend fun saveIncludeSpecials(includeSpecials: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_INCLUDE_SPECIALS] = includeSpecials
        }
    }

    override fun observeIncludeSpecials(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_INCLUDE_SPECIALS] ?: false
        }

    override suspend fun getIncludeSpecials(): Boolean =
        dataStore.data.first()[KEY_INCLUDE_SPECIALS] ?: false

    override suspend fun saveLastTraktUserId(userId: String?) {
        dataStore.edit { preferences ->
            if (userId != null) {
                preferences[KEY_LAST_TRAKT_USER_ID] = userId
            } else {
                preferences.remove(KEY_LAST_TRAKT_USER_ID)
            }
        }
    }

    override suspend fun getLastTraktUserId(): String? {
        return dataStore.data.first()[KEY_LAST_TRAKT_USER_ID]
    }

    override suspend fun setBackgroundSyncEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_BACKGROUND_SYNC_ENABLED] = enabled
        }
    }

    override fun observeBackgroundSyncEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_BACKGROUND_SYNC_ENABLED] ?: true
        }

    override suspend fun setAutoBackupEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_AUTO_BACKUP_ENABLED] = enabled
        }
    }

    override fun observeAutoBackupEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_AUTO_BACKUP_ENABLED] ?: false
        }

    override suspend fun saveAutoBackupInterval(interval: AutoBackupInterval) {
        dataStore.edit { preferences ->
            preferences[KEY_AUTO_BACKUP_INTERVAL] = interval.name
        }
    }

    override fun observeAutoBackupInterval(): Flow<AutoBackupInterval> =
        dataStore.data.map { preferences ->
            AutoBackupInterval.fromName(preferences[KEY_AUTO_BACKUP_INTERVAL])
        }

    override suspend fun saveBackupFolder(folder: String?) {
        dataStore.edit { preferences ->
            when (folder) {
                null -> preferences.remove(KEY_BACKUP_FOLDER)
                else -> preferences[KEY_BACKUP_FOLDER] = folder
            }
        }
    }

    override fun observeBackupFolder(): Flow<String?> =
        dataStore.data.map { preferences -> preferences[KEY_BACKUP_FOLDER] }

    override suspend fun getBackupFolder(): String? =
        dataStore.data.map { preferences -> preferences[KEY_BACKUP_FOLDER] }.first()

    override suspend fun saveBackupFileName(fileName: String) {
        dataStore.edit { preferences -> preferences[KEY_BACKUP_FILE_NAME] = fileName }
    }

    override fun observeBackupFileName(): Flow<String> =
        dataStore.data.map { preferences -> preferences[KEY_BACKUP_FILE_NAME] ?: BackupFileName.Default }

    override suspend fun getBackupFileName(): String =
        dataStore.data.map { preferences -> preferences[KEY_BACKUP_FILE_NAME] ?: BackupFileName.Default }.first()

    override suspend fun setLastSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_SYNC_TIMESTAMP] = timestamp
        }
    }

    override fun observeLastSyncTimestamp(): Flow<Long?> =
        dataStore.data.map { preferences ->
            preferences[KEY_LAST_SYNC_TIMESTAMP]
        }

    override suspend fun setEpisodeNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_EPISODE_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    override fun observeEpisodeNotificationsEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_EPISODE_NOTIFICATIONS_ENABLED] ?: false
        }

    override suspend fun getEpisodeNotificationsEnabled(): Boolean =
        dataStore.data.first()[KEY_EPISODE_NOTIFICATIONS_ENABLED] ?: false

    override suspend fun setNotificationPermissionAsked(asked: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIFICATION_PERMISSION_ASKED] = asked
        }
    }

    override fun observeNotificationPermissionAsked(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_NOTIFICATION_PERMISSION_ASKED] ?: false
        }

    override suspend fun getNotificationPermissionAsked(): Boolean =
        dataStore.data.first()[KEY_NOTIFICATION_PERMISSION_ASKED] ?: false

    override suspend fun setShowNotificationRationale(show: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SHOW_NOTIFICATION_RATIONALE] = show
        }
    }

    override fun observeShowNotificationRationale(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_SHOW_NOTIFICATION_RATIONALE] ?: false
        }

    override suspend fun setRequestNotificationPermission(request: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_REQUEST_NOTIFICATION_PERMISSION] = request
        }
    }

    override fun observeRequestNotificationPermission(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_REQUEST_NOTIFICATION_PERMISSION] ?: false
        }

    override suspend fun saveLibrarySortOption(sortOption: String) {
        dataStore.edit { preferences ->
            preferences[KEY_LIBRARY_SORT_OPTION] = sortOption
        }
    }

    override fun observeLibrarySortOption(): Flow<String> =
        dataStore.data.map { preferences ->
            preferences[KEY_LIBRARY_SORT_OPTION] ?: "ADDED_DESC"
        }

    override suspend fun saveUpNextSortOption(sortOption: String) {
        dataStore.edit { preferences ->
            preferences[KEY_UPNEXT_SORT_OPTION] = sortOption
        }
    }

    override fun observeUpNextSortOption(): Flow<String> =
        dataStore.data.map { preferences ->
            preferences[KEY_UPNEXT_SORT_OPTION] ?: "LAST_WATCHED"
        }

    override suspend fun saveWatchlistSortOption(sortOption: String) {
        dataStore.edit { preferences ->
            preferences[KEY_WATCHLIST_SORT_OPTION] = sortOption
        }
    }

    override fun observeWatchlistSortOption(): Flow<String> =
        dataStore.data.map { preferences ->
            preferences[KEY_WATCHLIST_SORT_OPTION] ?: "ADDED_DESC"
        }

    override suspend fun setLastUpNextSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_UPNEXT_SYNC_TIMESTAMP] = timestamp
        }
    }

    override fun observeLastUpNextSyncTimestamp(): Flow<Long?> =
        dataStore.data.map { preferences ->
            preferences[KEY_LAST_UPNEXT_SYNC_TIMESTAMP]
        }

    override suspend fun setLastTokenRefreshTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_TOKEN_REFRESH_TIMESTAMP] = timestamp
        }
    }

    override fun observeLastTokenRefreshTimestamp(): Flow<Long?> =
        dataStore.data.map { preferences ->
            preferences[KEY_LAST_TOKEN_REFRESH_TIMESTAMP]
        }

    override suspend fun saveGenreShowCategory(category: String) {
        dataStore.edit { preferences ->
            preferences[KEY_GENRE_SHOW_CATEGORY] = category
        }
    }

    override suspend fun getGenreShowCategory(): String =
        dataStore.data.first()[KEY_GENRE_SHOW_CATEGORY] ?: "POPULAR"

    override fun observeGenreShowCategory(): Flow<String> =
        dataStore.data.map { preferences ->
            preferences[KEY_GENRE_SHOW_CATEGORY] ?: "POPULAR"
        }

    override suspend fun setCrashReportingEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_CRASH_REPORTING_ENABLED] = enabled
        }
    }

    override fun observeCrashReportingEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_CRASH_REPORTING_ENABLED] ?: true
        }

    override suspend fun setUsageSharingEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_USAGE_SHARING_ENABLED] = enabled
        }
    }

    override fun observeUsageSharingEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_USAGE_SHARING_ENABLED] ?: false
        }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] ?: false
        }

    override suspend fun getOnboardingCompleted(): Boolean =
        dataStore.data.first()[KEY_ONBOARDING_COMPLETED] ?: false

    override suspend fun setDebugMenuEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_DEBUG_MENU_ENABLED] = enabled
        }
    }

    override fun observeDebugMenuEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_DEBUG_MENU_ENABLED] ?: false
        }

    override suspend fun saveAccountType(override: String?) {
        dataStore.edit { preferences ->
            if (override != null) {
                preferences[KEY_ACCOUNT_TYPE] = override
            } else {
                preferences.remove(KEY_ACCOUNT_TYPE)
            }
        }
    }

    override fun observeAccountType(): Flow<String?> =
        dataStore.data.map { preferences ->
            preferences[KEY_ACCOUNT_TYPE]
        }

    override suspend fun saveHapticFeedbackEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_HAPTIC_FEEDBACK_ENABLED] = enabled
        }
    }

    override fun observeHapticFeedbackEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_HAPTIC_FEEDBACK_ENABLED] ?: true
        }

    override suspend fun saveSeasonSortOrder(sortOrder: SeasonSortOrder) {
        dataStore.edit { preferences ->
            preferences[KEY_SEASON_SORT_ORDER] = sortOrder.name
        }
    }

    override fun observeSeasonSortOrder(): Flow<SeasonSortOrder> =
        dataStore.data.map { preferences ->
            when (preferences[KEY_SEASON_SORT_ORDER]) {
                SeasonSortOrder.NEWEST_FIRST.name -> SeasonSortOrder.NEWEST_FIRST
                else -> SeasonSortOrder.OLDEST_FIRST
            }
        }

    override suspend fun saveBlurUnwatchedEpisodeImages(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_BLUR_UNWATCHED_EPISODE_IMAGES] = enabled
        }
    }

    override fun observeBlurUnwatchedEpisodeImages(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_BLUR_UNWATCHED_EPISODE_IMAGES] ?: false
        }

    override suspend fun saveHeaderMotionEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_HEADER_MOTION_ENABLED] = enabled
        }
    }

    override fun observeHeaderMotionEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_HEADER_MOTION_ENABLED] ?: true
        }

    override suspend fun saveHiddenDiscoverSections(sections: Set<DiscoverSection>) {
        dataStore.edit { preferences ->
            preferences[KEY_HIDDEN_DISCOVER_SECTIONS] = sections.map { it.name }.toSet()
        }
    }

    override fun observeHiddenDiscoverSections(): Flow<Set<DiscoverSection>> =
        dataStore.data.map { preferences ->
            preferences[KEY_HIDDEN_DISCOVER_SECTIONS]
                ?.mapNotNull { name -> DiscoverSection.entries.firstOrNull { it.name == name } }
                ?.toSet()
                ?: emptySet()
        }

    override suspend fun updateDiscoverSectionVisibility(section: DiscoverSection, visible: Boolean) {
        dataStore.edit { preferences ->
            val current = preferences[KEY_HIDDEN_DISCOVER_SECTIONS].orEmpty()
            preferences[KEY_HIDDEN_DISCOVER_SECTIONS] =
                if (visible) current - section.name else current + section.name
        }
    }

    override suspend fun saveFontSizePercent(percent: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_FONT_SIZE_PERCENT] = percent
        }
    }

    override fun observeFontSizePercent(): Flow<Int> =
        dataStore.data.map { preferences ->
            (preferences[KEY_FONT_SIZE_PERCENT] ?: FONT_SIZE_DEFAULT).coerceIn(FONT_SIZE_MIN, FONT_SIZE_MAX)
        }

    override suspend fun savePosterWidth(width: PosterWidth) {
        dataStore.edit { preferences ->
            preferences[KEY_POSTER_WIDTH] = width.name
        }
    }

    override fun observePosterWidth(): Flow<PosterWidth> =
        dataStore.data.map { preferences ->
            preferences[KEY_POSTER_WIDTH].toPosterWidth()
        }

    override suspend fun saveLandscapeWidth(width: PosterWidth) {
        dataStore.edit { preferences ->
            preferences[KEY_LANDSCAPE_WIDTH] = width.name
        }
    }

    override fun observeLandscapeWidth(): Flow<PosterWidth> =
        dataStore.data.map { preferences ->
            preferences[KEY_LANDSCAPE_WIDTH].toPosterWidth()
        }

    override suspend fun savePosterCornerStyle(style: PosterCornerStyle) {
        dataStore.edit { preferences ->
            preferences[KEY_POSTER_CORNER_STYLE] = style.name
        }
    }

    override fun observePosterCornerStyle(): Flow<PosterCornerStyle> =
        dataStore.data.map { preferences ->
            when (preferences[KEY_POSTER_CORNER_STYLE]) {
                PosterCornerStyle.CLASSIC.name -> PosterCornerStyle.CLASSIC
                PosterCornerStyle.ROUNDED.name -> PosterCornerStyle.ROUNDED
                PosterCornerStyle.PILL.name -> PosterCornerStyle.PILL
                else -> PosterCornerStyle.SHARP
            }
        }

    override suspend fun saveWidgetTheme(appTheme: AppTheme?) {
        dataStore.edit { preferences ->
            if (appTheme == null) {
                preferences.remove(KEY_WIDGET_THEME)
            } else {
                preferences[KEY_WIDGET_THEME] = appTheme.name
            }
        }
    }

    override fun observeWidgetTheme(): Flow<AppTheme?> =
        dataStore.data.map { preferences ->
            preferences[KEY_WIDGET_THEME].toAppTheme()
        }

    override suspend fun saveQuickRateEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_QUICK_RATE_ENABLED] = enabled
        }
    }

    override fun observeQuickRateEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_QUICK_RATE_ENABLED] ?: false
        }

    override suspend fun saveCustomWatchDateEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_CUSTOM_WATCH_DATE_ENABLED] = enabled
        }
    }

    override fun observeCustomWatchDateEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_CUSTOM_WATCH_DATE_ENABLED] ?: false
        }

    override suspend fun saveMultiplePlaysEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_MULTIPLE_PLAYS_ENABLED] = enabled
        }
    }

    override fun observeMultiplePlaysEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_MULTIPLE_PLAYS_ENABLED] ?: true
        }

    override suspend fun saveSeenHighlights(highlights: Set<String>) {
        dataStore.edit { preferences ->
            preferences[KEY_WHATS_NEW_SEEN_HIGHLIGHTS] = highlights
        }
    }

    override fun observeSeenHighlights(): Flow<Set<String>?> =
        dataStore.data.map { preferences ->
            preferences[KEY_WHATS_NEW_SEEN_HIGHLIGHTS]
        }

    override suspend fun saveWhatsNewEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_WHATS_NEW_ENABLED] = enabled
        }
    }

    override fun observeWhatsNewEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[KEY_WHATS_NEW_ENABLED] ?: true
        }

    private fun String?.toPosterWidth(): PosterWidth =
        when (this) {
            PosterWidth.COMPACT.name -> PosterWidth.COMPACT
            PosterWidth.COMFORTABLE.name -> PosterWidth.COMFORTABLE
            PosterWidth.LARGE.name -> PosterWidth.LARGE
            else -> PosterWidth.STANDARD
        }

    private fun String?.toAppTheme(): AppTheme? = AppTheme.entries.firstOrNull { it.name == this }

    public companion object {
        private const val FONT_SIZE_DEFAULT = 100
        private const val FONT_SIZE_MIN = 85
        private const val FONT_SIZE_MAX = 130

        public val KEY_THEME: Preferences.Key<String> = stringPreferencesKey("app_theme")
        public val KEY_LANGUAGE: Preferences.Key<String> = stringPreferencesKey("app_language")
        public val KEY_LIST_STYLE: Preferences.Key<String> = stringPreferencesKey("list_style")
        public val KEY_CAST_LIST_STYLE: Preferences.Key<String> = stringPreferencesKey("cast_list_style")
        public val KEY_EPISODE_CARD_STYLE: Preferences.Key<String> = stringPreferencesKey("episode_card_style")
        public val KEY_IMAGE_QUALITY: Preferences.Key<String> = stringPreferencesKey("image_quality")
        public val KEY_OPEN_TRAILERS_IN_YOUTUBE: Preferences.Key<Boolean> = booleanPreferencesKey("open_trailers_in_youtube")
        public val KEY_INCLUDE_SPECIALS: Preferences.Key<Boolean> = booleanPreferencesKey("include_specials")
        public val KEY_LAST_TRAKT_USER_ID: Preferences.Key<String> = stringPreferencesKey("last_trakt_user_id")
        public val KEY_BACKGROUND_SYNC_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("background_sync_enabled")
        public val KEY_LAST_SYNC_TIMESTAMP: Preferences.Key<Long> = longPreferencesKey("last_sync_timestamp")
        public val KEY_EPISODE_NOTIFICATIONS_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("episode_notifications_enabled")
        public val KEY_NOTIFICATION_PERMISSION_ASKED: Preferences.Key<Boolean> = booleanPreferencesKey("notification_permission_asked")
        public val KEY_SHOW_NOTIFICATION_RATIONALE: Preferences.Key<Boolean> = booleanPreferencesKey("show_notification_rationale")
        public val KEY_REQUEST_NOTIFICATION_PERMISSION: Preferences.Key<Boolean> = booleanPreferencesKey("request_notification_permission")
        public val KEY_LIBRARY_SORT_OPTION: Preferences.Key<String> = stringPreferencesKey("library_sort_option")
        public val KEY_UPNEXT_SORT_OPTION: Preferences.Key<String> = stringPreferencesKey("upnext_sort_option")
        public val KEY_WATCHLIST_SORT_OPTION: Preferences.Key<String> = stringPreferencesKey("watchlist_sort_option")
        public val KEY_LAST_UPNEXT_SYNC_TIMESTAMP: Preferences.Key<Long> = longPreferencesKey("last_upnext_sync_timestamp")
        public val KEY_GENRE_SHOW_CATEGORY: Preferences.Key<String> = stringPreferencesKey("genre_show_category")
        public val KEY_CRASH_REPORTING_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("crash_reporting_enabled")
        public val KEY_USAGE_SHARING_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("usage_sharing_enabled")
        public val KEY_ONBOARDING_COMPLETED: Preferences.Key<Boolean> = booleanPreferencesKey("onboarding_completed")
        public val KEY_LAST_TOKEN_REFRESH_TIMESTAMP: Preferences.Key<Long> = longPreferencesKey("last_token_refresh_timestamp")
        public val KEY_DEBUG_MENU_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("debug_menu_enabled")
        public val KEY_ACCOUNT_TYPE: Preferences.Key<String> = stringPreferencesKey("account_type")
        public val KEY_HAPTIC_FEEDBACK_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("haptic_feedback_enabled")
        public val KEY_SEASON_SORT_ORDER: Preferences.Key<String> = stringPreferencesKey("season_sort_order")
        public val KEY_BLUR_UNWATCHED_EPISODE_IMAGES: Preferences.Key<Boolean> =
            booleanPreferencesKey("blur_unwatched_episode_images")
        public val KEY_HEADER_MOTION_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("header_motion_enabled")
        public val KEY_HIDDEN_DISCOVER_SECTIONS: Preferences.Key<Set<String>> =
            stringSetPreferencesKey("hidden_discover_sections")
        public val KEY_WHATS_NEW_SEEN_HIGHLIGHTS: Preferences.Key<Set<String>> =
            stringSetPreferencesKey("whats_new_seen_highlights")
        public val KEY_WHATS_NEW_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("whats_new_enabled")
        public val KEY_FONT_SIZE_PERCENT: Preferences.Key<Int> = intPreferencesKey("font_size_percent")
        public val KEY_POSTER_WIDTH: Preferences.Key<String> = stringPreferencesKey("poster_width")
        public val KEY_LANDSCAPE_WIDTH: Preferences.Key<String> = stringPreferencesKey("landscape_width")
        public val KEY_POSTER_CORNER_STYLE: Preferences.Key<String> = stringPreferencesKey("poster_corner_style")
        public val KEY_WIDGET_THEME: Preferences.Key<String> = stringPreferencesKey("widget_theme")
        public val KEY_QUICK_RATE_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("quick_rate_enabled")
        public val KEY_CUSTOM_WATCH_DATE_ENABLED: Preferences.Key<Boolean> =
            booleanPreferencesKey("custom_watch_date_enabled")
        public val KEY_MULTIPLE_PLAYS_ENABLED: Preferences.Key<Boolean> =
            booleanPreferencesKey("multiple_plays_enabled")
        public val KEY_AUTO_BACKUP_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("auto_backup_enabled")
        public val KEY_BACKUP_FOLDER: Preferences.Key<String> = stringPreferencesKey("backup_folder")
        public val KEY_BACKUP_FILE_NAME: Preferences.Key<String> = stringPreferencesKey("backup_file_name")
        public val KEY_AUTO_BACKUP_INTERVAL: Preferences.Key<String> = stringPreferencesKey("auto_backup_interval")
    }
}
