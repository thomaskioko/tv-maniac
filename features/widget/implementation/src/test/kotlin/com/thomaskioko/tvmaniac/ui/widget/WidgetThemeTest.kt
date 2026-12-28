package com.thomaskioko.tvmaniac.ui.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.test.core.app.ApplicationProvider
import com.thomaskioko.tvmaniac.compose.theme.DarkColorScheme
import com.thomaskioko.tvmaniac.compose.theme.LightColorScheme
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WidgetThemeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `should use the light colors given the light theme`() {
        surfaceOf(AppTheme.LIGHT_THEME) shouldBe LightColorScheme.surface
    }

    @Test
    fun `should use the dark colors given the dark theme`() {
        surfaceOf(AppTheme.DARK_THEME) shouldBe DarkColorScheme.surface
    }

    @Test
    @Config(qualifiers = "notnight")
    fun `should use the light colors given the system theme and a light phone`() {
        surfaceOf(AppTheme.SYSTEM_THEME) shouldBe LightColorScheme.surface
    }

    @Test
    @Config(qualifiers = "night")
    fun `should use the dark colors given the system theme and a dark phone`() {
        surfaceOf(AppTheme.SYSTEM_THEME) shouldBe DarkColorScheme.surface
    }

    private fun surfaceOf(theme: AppTheme): Color {
        var surface = Color.Unspecified
        runGlanceAppWidgetUnitTest {
            setContext(context)
            provideComposable {
                WidgetTheme(theme) { surface = GlanceTheme.colors.surface.getColor(context) }
            }
            awaitIdle()
        }
        return surface
    }
}
