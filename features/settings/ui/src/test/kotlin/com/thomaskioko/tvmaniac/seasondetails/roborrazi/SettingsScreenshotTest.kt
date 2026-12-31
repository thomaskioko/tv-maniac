package com.thomaskioko.tvmaniac.seasondetails.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsEpisodeCardStyle
import com.thomaskioko.tvmaniac.settings.ui.SettingsScreen
import com.thomaskioko.tvmaniac.settings.ui.accountLoggedOutState
import com.thomaskioko.tvmaniac.settings.ui.accountLoggingOutState
import com.thomaskioko.tvmaniac.settings.ui.accountState
import com.thomaskioko.tvmaniac.settings.ui.accountSwitchDialogState
import com.thomaskioko.tvmaniac.settings.ui.accountSwitchState
import com.thomaskioko.tvmaniac.settings.ui.accountSwitchingState
import com.thomaskioko.tvmaniac.settings.ui.appearanceLockedState
import com.thomaskioko.tvmaniac.settings.ui.appearanceState
import com.thomaskioko.tvmaniac.settings.ui.backupAutoBackupFailedState
import com.thomaskioko.tvmaniac.settings.ui.backupAutoBackupNeverRunState
import com.thomaskioko.tvmaniac.settings.ui.backupAutoBackupOnState
import com.thomaskioko.tvmaniac.settings.ui.backupAutoBackupRunningState
import com.thomaskioko.tvmaniac.settings.ui.backupExportingState
import com.thomaskioko.tvmaniac.settings.ui.backupImportingState
import com.thomaskioko.tvmaniac.settings.ui.backupLockedState
import com.thomaskioko.tvmaniac.settings.ui.backupRestoreConfirmConnectedState
import com.thomaskioko.tvmaniac.settings.ui.backupRestoreSummaryState
import com.thomaskioko.tvmaniac.settings.ui.backupRestoreSummaryWithSkipsState
import com.thomaskioko.tvmaniac.settings.ui.backupState
import com.thomaskioko.tvmaniac.settings.ui.behaviorLockedState
import com.thomaskioko.tvmaniac.settings.ui.behaviorState
import com.thomaskioko.tvmaniac.settings.ui.components.BackupFileNameDialog
import com.thomaskioko.tvmaniac.settings.ui.defaultState
import com.thomaskioko.tvmaniac.settings.ui.discoverSectionsState
import com.thomaskioko.tvmaniac.settings.ui.episodeCardStyleState
import com.thomaskioko.tvmaniac.settings.ui.fontSizeScaledLayoutState
import com.thomaskioko.tvmaniac.settings.ui.infoChangeLogState
import com.thomaskioko.tvmaniac.settings.ui.infoState
import com.thomaskioko.tvmaniac.settings.ui.layoutState
import com.thomaskioko.tvmaniac.settings.ui.licensesState
import com.thomaskioko.tvmaniac.settings.ui.loadingState
import com.thomaskioko.tvmaniac.settings.ui.loggedInState
import com.thomaskioko.tvmaniac.settings.ui.notificationsLockedState
import com.thomaskioko.tvmaniac.settings.ui.notificationsState
import com.thomaskioko.tvmaniac.settings.ui.posterStyleLockedState
import com.thomaskioko.tvmaniac.settings.ui.posterStyleMixedState
import com.thomaskioko.tvmaniac.settings.ui.posterStyleState
import com.thomaskioko.tvmaniac.settings.ui.privacyState
import com.thomaskioko.tvmaniac.settings.ui.widgetAppearanceLockedState
import com.thomaskioko.tvmaniac.settings.ui.widgetAppearanceState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class SettingsScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun settingsScreenLoadingState() {
        composeTestRule.captureMultiDevice("SettingsScreenLoadingState") {
            TvManiacBackground {
                SettingsScreen(
                    state = loadingState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenDefaultState() {
        composeTestRule.captureMultiDevice("SettingsScreenDefaultState") {
            TvManiacBackground {
                SettingsScreen(
                    state = defaultState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenLogInState() {
        composeTestRule.captureMultiDevice("SettingsScreenLogInState") {
            TvManiacBackground {
                SettingsScreen(
                    state = loggedInState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenLayoutPage() {
        composeTestRule.captureMultiDevice("SettingsScreenLayoutPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = layoutState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenLayoutPageFontSizeScaled() {
        composeTestRule.captureMultiDevice("SettingsScreenLayoutPageFontSizeScaled") {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = density.fontScale * FONT_SIZE_SCALE_PERCENT / 100f,
                ),
            ) {
                TvManiacBackground {
                    SettingsScreen(
                        state = fontSizeScaledLayoutState,
                        onAction = {},
                    )
                }
            }
        }
    }

    @Test
    fun settingsScreenDiscoverSectionsPage() {
        composeTestRule.captureMultiDevice("SettingsScreenDiscoverSectionsPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = discoverSectionsState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenPosterStylePage() {
        composeTestRule.captureMultiDevice("SettingsScreenPosterStylePage") {
            TvManiacBackground {
                SettingsScreen(
                    state = posterStyleState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenPosterStylePageLocked() {
        composeTestRule.captureMultiDevice("SettingsScreenPosterStylePageLocked") {
            TvManiacBackground {
                SettingsScreen(
                    state = posterStyleLockedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenPosterStylePageMixed() {
        composeTestRule.captureMultiDevice("SettingsScreenPosterStylePageMixed") {
            TvManiacBackground {
                SettingsScreen(
                    state = posterStyleMixedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenEpisodeCardStylePageDetailed() {
        composeTestRule.captureMultiDevice("SettingsScreenEpisodeCardStylePageDetailed") {
            TvManiacBackground {
                SettingsScreen(
                    state = episodeCardStyleState.copy(episodeCardStyle = SettingsEpisodeCardStyle.DETAILED),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenEpisodeCardStylePageDetailedTextScaled() {
        composeTestRule.captureMultiDevice("SettingsScreenEpisodeCardStylePageDetailedTextScaled") {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = LARGE_TEXT_SCALE),
            ) {
                TvManiacBackground {
                    SettingsScreen(
                        state = episodeCardStyleState.copy(episodeCardStyle = SettingsEpisodeCardStyle.DETAILED),
                        onAction = {},
                    )
                }
            }
        }
    }

    @Test
    fun settingsScreenEpisodeCardStylePageCompact() {
        composeTestRule.captureMultiDevice("SettingsScreenEpisodeCardStylePageCompact") {
            TvManiacBackground {
                SettingsScreen(
                    state = episodeCardStyleState.copy(episodeCardStyle = SettingsEpisodeCardStyle.COMPACT),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenEpisodeCardStylePageCompactTextScaled() {
        composeTestRule.captureMultiDevice("SettingsScreenEpisodeCardStylePageCompactTextScaled") {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = LARGE_TEXT_SCALE),
            ) {
                TvManiacBackground {
                    SettingsScreen(
                        state = episodeCardStyleState.copy(episodeCardStyle = SettingsEpisodeCardStyle.COMPACT),
                        onAction = {},
                    )
                }
            }
        }
    }

    @Test
    fun settingsScreenEpisodeCardStylePagePoster() {
        composeTestRule.captureMultiDevice("SettingsScreenEpisodeCardStylePagePoster") {
            TvManiacBackground {
                SettingsScreen(
                    state = episodeCardStyleState.copy(episodeCardStyle = SettingsEpisodeCardStyle.POSTER),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenEpisodeCardStylePagePosterTextScaled() {
        composeTestRule.captureMultiDevice("SettingsScreenEpisodeCardStylePagePosterTextScaled") {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = LARGE_TEXT_SCALE),
            ) {
                TvManiacBackground {
                    SettingsScreen(
                        state = episodeCardStyleState.copy(episodeCardStyle = SettingsEpisodeCardStyle.POSTER),
                        onAction = {},
                    )
                }
            }
        }
    }

    @Test
    fun settingsScreenWidgetAppearancePage() {
        composeTestRule.captureMultiDevice("SettingsScreenWidgetAppearancePage") {
            TvManiacBackground {
                SettingsScreen(
                    state = widgetAppearanceState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenWidgetAppearancePageLocked() {
        composeTestRule.captureMultiDevice("SettingsScreenWidgetAppearancePageLocked") {
            TvManiacBackground {
                SettingsScreen(
                    state = widgetAppearanceLockedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenAppearancePage() {
        composeTestRule.captureMultiDevice("SettingsScreenAppearancePage") {
            TvManiacBackground {
                SettingsScreen(
                    state = appearanceState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenAppearancePageLocked() {
        composeTestRule.captureMultiDevice("SettingsScreenAppearancePageLocked") {
            TvManiacBackground {
                SettingsScreen(
                    state = appearanceLockedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBehaviorPage() {
        composeTestRule.captureMultiDevice("SettingsScreenBehaviorPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = behaviorState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBehaviorPageLocked() {
        composeTestRule.captureMultiDevice("SettingsScreenBehaviorPageLocked") {
            TvManiacBackground {
                SettingsScreen(
                    state = behaviorLockedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenNotificationsPage() {
        composeTestRule.captureMultiDevice("SettingsScreenNotificationsPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = notificationsState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenNotificationsPageLocked() {
        composeTestRule.captureMultiDevice("SettingsScreenNotificationsPageLocked") {
            TvManiacBackground {
                SettingsScreen(
                    state = notificationsLockedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenPrivacyPage() {
        composeTestRule.captureMultiDevice("SettingsScreenPrivacyPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = privacyState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPage() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageLocked() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageLocked") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupLockedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageExporting() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageExporting") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupExportingState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageImporting() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageImporting") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupImportingState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageRestoreConfirmConnected() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageRestoreConfirmConnected", shouldCompareDarkMode = false) {
            TvManiacBackground {
                SettingsScreen(
                    state = backupRestoreConfirmConnectedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageRestoreSummary() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageRestoreSummary") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupRestoreSummaryState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageRestoreSummaryWithSkips() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageRestoreSummaryWithSkips") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupRestoreSummaryWithSkipsState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageAutoBackupOn() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageAutoBackupOn") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupAutoBackupOnState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageAutoBackupNeverRun() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageAutoBackupNeverRun") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupAutoBackupNeverRunState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageAutoBackupFailed() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageAutoBackupFailed") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupAutoBackupFailedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageAutoBackupRunning() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageAutoBackupRunning") {
            TvManiacBackground {
                SettingsScreen(
                    state = backupAutoBackupRunningState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenBackupPageFileNameDialog() {
        composeTestRule.captureMultiDevice("SettingsScreenBackupPageFileNameDialog") {
            TvManiacBackground {
                BackupFileNameDialog(
                    settings = backupAutoBackupOnState.backup.autoBackup,
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenInfoPage() {
        composeTestRule.captureMultiDevice("SettingsScreenInfoPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = infoState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenInfoPageChangeLog() {
        composeTestRule.captureMultiDevice("SettingsScreenInfoPageChangeLog") {
            TvManiacBackground {
                SettingsScreen(
                    state = infoChangeLogState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenLicensesPage() {
        composeTestRule.captureMultiDevice("SettingsScreenLicensesPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = licensesState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenTraktPage() {
        composeTestRule.captureMultiDevice("SettingsScreenTraktPage") {
            TvManiacBackground {
                SettingsScreen(
                    state = accountState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenTraktPageLoggedOut() {
        composeTestRule.captureMultiDevice("SettingsScreenTraktPageLoggedOut") {
            TvManiacBackground {
                SettingsScreen(
                    state = accountLoggedOutState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenAccountSwitchAffordance() {
        composeTestRule.captureMultiDevice("SettingsScreenAccountSwitchAffordance") {
            TvManiacBackground {
                SettingsScreen(
                    state = accountSwitchState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenAccountSwitchDialog() {
        composeTestRule.captureMultiDevice("SettingsScreenAccountSwitchDialog") {
            TvManiacBackground {
                SettingsScreen(
                    state = accountSwitchDialogState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenAccountSwitching() {
        composeTestRule.captureMultiDevice("SettingsScreenAccountSwitching") {
            TvManiacBackground {
                SettingsScreen(
                    state = accountSwitchingState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun settingsScreenAccountLoggingOut() {
        composeTestRule.captureMultiDevice("SettingsScreenAccountLoggingOut") {
            TvManiacBackground {
                SettingsScreen(
                    state = accountLoggingOutState,
                    onAction = {},
                )
            }
        }
    }
}

private const val FONT_SIZE_SCALE_PERCENT = 130
private const val LARGE_TEXT_SCALE = 2f
