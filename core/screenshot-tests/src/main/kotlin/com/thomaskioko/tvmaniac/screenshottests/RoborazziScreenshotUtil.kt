package com.thomaskioko.tvmaniac.screenshottests

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.RoborazziOptions.RecordOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import org.robolectric.RuntimeEnvironment

internal val DefaultRoborazziOptions: RoborazziOptions = RoborazziOptions(
    compareOptions = CompareOptions(changeThreshold = 0.01f),
    recordOptions = RecordOptions(resizeScale = 0.5),
)

internal enum class DefaultTestDevices(val spec: String) {
    Pixel7(RobolectricDeviceQualifiers.Pixel7),
}

public fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.captureMultiDevice(
    name: String,
    shouldCompareDarkMode: Boolean = true,
    themes: List<Theme> = defaultThemes(shouldCompareDarkMode),
    beforeCapture: (Theme) -> Unit = {},
    content: @Composable () -> Unit,
) {
    DefaultTestDevices.entries.forEach {
        this.captureMultiTheme(
            deviceSpec = it.spec,
            name = name,
            themes = themes,
            beforeCapture = beforeCapture,
            content = content,
        )
    }
}

public fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.captureTablet(
    name: String,
    content: @Composable () -> Unit,
) {
    captureMultiTheme(name = name, deviceSpec = RobolectricDeviceQualifiers.MediumTablet, content = content)
}

private fun defaultThemes(shouldCompareDarkMode: Boolean): List<Theme> =
    if (shouldCompareDarkMode) listOf(Theme.DARK_THEME, Theme.LIGHT_THEME) else listOf(Theme.LIGHT_THEME)

/** Takes one screenshot for each theme, light and dark by default. */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.captureMultiTheme(
    name: String,
    deviceSpec: String,
    overrideFileName: String? = null,
    themes: List<Theme> = defaultThemes(shouldCompareDarkMode = true),
    beforeCapture: (Theme) -> Unit = {},
    content: @Composable () -> Unit,
) {
    // Set qualifiers from specs
    RuntimeEnvironment.setQualifiers(deviceSpec)

    var appTheme by mutableStateOf(themes.first())

    this.setContent {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
        ) {
            TvManiacTheme(
                appTheme = appTheme,
            ) {
                content()
            }
        }
    }

    themes.forEach { theme ->
        appTheme = theme
        this.waitForIdle()
        beforeCapture(theme)

        val filename = overrideFileName ?: name
        val themeDesc = theme.name.removeSuffix("_THEME").lowercase()

        this.onRoot()
            .captureRoboImage(
                "src/test/screenshots/" + filename + "_$themeDesc" + ".png",
                roborazziOptions = DefaultRoborazziOptions,
            )
    }
}
