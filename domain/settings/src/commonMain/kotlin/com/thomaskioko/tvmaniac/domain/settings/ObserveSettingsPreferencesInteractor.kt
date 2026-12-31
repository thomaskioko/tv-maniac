package com.thomaskioko.tvmaniac.domain.settings

import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.core.theme.api.ImageQuality
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
public class ObserveSettingsPreferencesInteractor(
    private val datastoreRepository: DatastoreRepository,
    private val dateTimeProvider: DateTimeProvider,
) : SubjectInteractor<Unit, SettingsPreferences>() {

    override fun createObservable(params: Unit): Flow<SettingsPreferences> {
        return combine(
            datastoreRepository.observeImageQuality(),
            datastoreRepository.observeTheme(),
            datastoreRepository.observeOpenTrailersInYoutube(),
            datastoreRepository.observeIncludeSpecials(),
            datastoreRepository.observeBackgroundSyncEnabled(),
            datastoreRepository.observeLastSyncTimestamp(),
            datastoreRepository.observeEpisodeNotificationsEnabled(),
            datastoreRepository.observeCrashReportingEnabled(),
            datastoreRepository.observeDebugMenuEnabled(),
            datastoreRepository.observeQuickRateEnabled(),
            datastoreRepository.observeMultiplePlaysEnabled(),
            datastoreRepository.observeLayoutPreferences(),
            datastoreRepository.observeWidgetTheme(),
            datastoreRepository.observeCustomWatchDateEnabled(),
            datastoreRepository.observeWhatsNewEnabled(),
        ) { imageQuality, theme, openTrailersInYoutube, includeSpecials, backgroundSyncEnabled,
            lastSyncTimestamp, episodeNotificationsEnabled, crashReportingEnabled, debugMenuEnabled,
            quickRateEnabled, multiplePlaysEnabled, layout, widgetTheme, customWatchDateEnabled, whatsNewEnabled,
            ->
            val lastSyncDate = lastSyncTimestamp?.let { dateTimeProvider.epochToDisplayDateTime(it) }
            SettingsPreferences(
                imageQuality = ImageQuality.valueOf(imageQuality.name),
                theme = Theme.valueOf(theme.name),
                openTrailersInYoutube = openTrailersInYoutube,
                includeSpecials = includeSpecials,
                backgroundSyncEnabled = backgroundSyncEnabled,
                lastSyncDate = lastSyncDate,
                showLastSyncDate = backgroundSyncEnabled && lastSyncDate != null,
                episodeNotificationsEnabled = episodeNotificationsEnabled,
                crashReportingEnabled = crashReportingEnabled,
                debugMenuEnabled = debugMenuEnabled,
                quickRateEnabled = quickRateEnabled,
                multiplePlaysEnabled = multiplePlaysEnabled,
                layout = layout,
                widgetTheme = widgetTheme?.let { Theme.valueOf(it.name) },
                customWatchDateEnabled = customWatchDateEnabled,
                whatsNewEnabled = whatsNewEnabled,
            )
        }
    }
}

public data class SettingsPreferences(
    val imageQuality: ImageQuality,
    val theme: Theme,
    val openTrailersInYoutube: Boolean,
    val includeSpecials: Boolean,
    val backgroundSyncEnabled: Boolean,
    val lastSyncDate: String?,
    val showLastSyncDate: Boolean,
    val episodeNotificationsEnabled: Boolean,
    val crashReportingEnabled: Boolean,
    val debugMenuEnabled: Boolean,
    val quickRateEnabled: Boolean,
    val multiplePlaysEnabled: Boolean,
    val layout: LayoutPreferences,
    val widgetTheme: Theme?,
    val customWatchDateEnabled: Boolean,
    val whatsNewEnabled: Boolean,
)
