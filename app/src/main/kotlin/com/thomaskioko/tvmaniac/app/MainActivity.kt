package com.thomaskioko.tvmaniac.app

import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.thomaskioko.tvmaniac.app.di.ActivityGraph
import com.thomaskioko.tvmaniac.app.ui.di.AppRootContent
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.compose.util.LocalHeaderMotionEnabled
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.DEEP_LINK_DEBUG_MENU
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_DEEP_LINK
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

public class MainActivity : ComponentActivity() {
    private lateinit var graph: ActivityGraph

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        graph = ActivityGraph.create(this)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        graph.authManagers.values.forEach { it.registerResult() }

        enableEdgeToEdge()

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val scaleX = ObjectAnimator.ofFloat(splashScreenView.iconView, View.SCALE_X, 1f, 0f)
            val scaleY = ObjectAnimator.ofFloat(splashScreenView.iconView, View.SCALE_Y, 1f, 0f)
            val alpha = ObjectAnimator.ofFloat(splashScreenView.view, View.ALPHA, 1f, 0f)

            listOf(scaleX, scaleY, alpha).forEach { animator ->
                animator.interpolator = AccelerateDecelerateInterpolator()
                animator.duration = 300L
            }

            alpha.doOnEnd { splashScreenView.remove() }

            scaleX.start()
            scaleY.start()
            alpha.start()
        }

        setContent {
            val appUiState by graph.rootPresenter.appUiState.collectAsState()
            val appTheme = appUiState.appTheme
            val useDarkTheme = shouldUseDarkTheme(appTheme)

            splashScreen.setKeepOnScreenCondition { appUiState.isFetching }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) {
                        useDarkTheme
                    },
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim,
                        darkScrim,
                    ) {
                        useDarkTheme
                    },
                )
                onDispose {}
            }

            val windowSizeClass = calculateWindowSizeClass(this)

            TvManiacTheme(
                appTheme = appTheme,
                windowWidthSizeClass = windowSizeClass.widthSizeClass,
                fontSizePercent = appUiState.fontSizePercent,
                posterWidthScale = appUiState.posterWidthScale,
                landscapeWidthScale = appUiState.landscapeWidthScale,
                posterCornerRadius = appUiState.posterCornerRadius.dp,
            ) {
                CompositionLocalProvider(
                    LocalHapticFeedbackEnabled provides appUiState.hapticFeedbackEnabled,
                    LocalBlurUnwatchedEnabled provides appUiState.blurImage,
                    LocalHeaderMotionEnabled provides appUiState.headerMotionEnabled,
                ) {
                    graph.AppRootContent()
                }
            }
        }

        if (savedInstanceState == null) {
            if (graph.debugConfig.isDebug) applyLaunchArguments()
            handleIntent(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun applyLaunchArguments() {
        val arguments = graph.launchScenarioSwitcher.argumentsUnlessRestartNeeded(intent.launchArguments())
            ?: restartProcess()
        graph.ioScope.launch { graph.launchArgumentsApplier.apply(arguments) }
    }

    private fun restartProcess(): Nothing {
        startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        exitProcess(0)
    }

    private fun handleIntent(intent: Intent?) {
        val url = intent?.dataString
        if (url != null) {
            graph.rootPresenter.onDeepLinkUrl(url)
            return
        }

        val deepLink = intent?.getStringExtra(EXTRA_DEEP_LINK)
        if (deepLink == DEEP_LINK_DEBUG_MENU) {
            graph.rootPresenter.onDeepLink(DeepLink.DebugMenu)
            return
        }

        intent?.notificationDeepLink()?.let(graph.rootPresenter::onDeepLink)
    }
}

@Composable
private fun shouldUseDarkTheme(appTheme: Theme): Boolean {
    return when (appTheme) {
        Theme.SYSTEM_THEME -> isSystemInDarkTheme()
        else -> appTheme.isDark
    }
}

/**
 * The default light scrim, as defined by androidx and the platform:
 * https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:activity/activity/src/main/java/androidx/activity/EdgeToEdge.kt;l=35-38;drc=27e7d52e8604a080133e8b842db10c89b4482598
 */
private val lightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)

/**
 * The default dark scrim, as defined by androidx and the platform:
 * https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:activity/activity/src/main/java/androidx/activity/EdgeToEdge.kt;l=40-44;drc=27e7d52e8604a080133e8b842db10c89b4482598
 */
private val darkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
