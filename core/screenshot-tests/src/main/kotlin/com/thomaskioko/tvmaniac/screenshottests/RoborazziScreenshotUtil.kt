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
    content: @Composable () -> Unit,
) {
    DefaultTestDevices.entries.forEach {
        this.captureMultiTheme(
            deviceSpec = it.spec,
            name = name,
            shouldCompareDarkMode = shouldCompareDarkMode,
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

/** Takes two screenshots combining light/dark themes. */
internal fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.captureMultiTheme(
    name: String,
    deviceSpec: String,
    overrideFileName: String? = null,
    shouldCompareDarkMode: Boolean = true,
    content: @Composable () -> Unit,
) {
    // Set qualifiers from specs
    RuntimeEnvironment.setQualifiers(deviceSpec)

    val themes = if (shouldCompareDarkMode) {
        listOf(Theme.DARK_THEME to "dark", Theme.LIGHT_THEME to "light")
    } else {
        listOf(Theme.LIGHT_THEME to "light")
    }

    var appTheme by mutableStateOf(themes.first().first)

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

    themes.forEach { (theme, themeDesc) ->
        appTheme = theme
        this.waitForIdle()

        val filename = overrideFileName ?: name

        this.onRoot()
            .captureRoboImage(
                "src/test/screenshots/" + filename + "_$themeDesc" + ".png",
                roborazziOptions = DefaultRoborazziOptions,
            )
    }
}
