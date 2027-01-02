package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.ui.graphics.Color
import com.thomaskioko.tvmaniac.compose.components.toScanlineConfiguration
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

internal class TvManiacColorSchemeTest {

    private val allThemes = listOf(
        LightTvManiacColorScheme,
        DarkTvManiacColorScheme,
        TerminalTvManiacColorScheme,
        AutumnTvManiacColorScheme,
        AquaTvManiacColorScheme,
        AmberTvManiacColorScheme,
        SnowTvManiacColorScheme,
        CrimsonTvManiacColorScheme,
    )

    @Test
    fun `should wrap the matching material color scheme for every theme`() {
        LightTvManiacColorScheme.material shouldBe LightColorScheme
        DarkTvManiacColorScheme.material shouldBe DarkColorScheme
        TerminalTvManiacColorScheme.material shouldBe TerminalColorScheme
        AutumnTvManiacColorScheme.material shouldBe AutumnColorScheme
        AquaTvManiacColorScheme.material shouldBe AquaColorScheme
        AmberTvManiacColorScheme.material shouldBe AmberColorScheme
        SnowTvManiacColorScheme.material shouldBe SnowColorScheme
        CrimsonTvManiacColorScheme.material shouldBe CrimsonColorScheme
    }

    @Test
    fun `should take buttonBackground and onButtonBackground from the material secondary roles`() {
        allThemes.forEach { scheme ->
            scheme.buttonBackground shouldBe scheme.material.secondary
            scheme.onButtonBackground shouldBe scheme.material.onSecondary
        }
    }

    @Test
    fun `should share the same fixed colors across every theme`() {
        allThemes.forEach { scheme ->
            scheme.success shouldBe Color(0xFF00B300)
            scheme.onSuccess shouldBe Color.White
            scheme.syncing shouldBe Color(0xFFCC5500)
            scheme.grey shouldBe Color(0xFF808080)
            scheme.placeholder shouldBe Color(0xFF888888)
            scheme.pageIndicator shouldBe Color(0xFF888888)
            scheme.shadow shouldBe Color.Black
            scheme.scrim shouldBe Color.Black
            scheme.onScrim shouldBe Color.White
        }
    }

    @Test
    fun `should give the labels pale colors only given a light background`() {
        val paleSchemes = allThemes.filter { it.greenLabel == greenLabelOnLight }

        paleSchemes shouldBe listOf(LightTvManiacColorScheme, AutumnTvManiacColorScheme)
        allThemes.forEach { scheme ->
            val isPale = scheme in paleSchemes
            scheme.greenLabel shouldBe if (isPale) greenLabelOnLight else greenLabelOnDark
            scheme.blueLabel shouldBe if (isPale) blueLabelOnLight else blueLabelOnDark
            scheme.orangeLabel shouldBe if (isPale) orangeLabelOnLight else orangeLabelOnDark
        }
    }

    @Test
    fun `should set surfaceVariant and onSurfaceVariant on light, dark and autumn`() {
        listOf(LightColorScheme, DarkColorScheme, AutumnColorScheme).forEach { scheme ->
            scheme.surfaceVariant shouldNotBe Color.Unspecified
            scheme.onSurfaceVariant shouldNotBe Color.Unspecified
        }
    }

    @Test
    fun `should map every Theme entry to its TvManiacColorScheme including system theme branching`() {
        Theme.LIGHT_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe LightTvManiacColorScheme
        Theme.DARK_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe DarkTvManiacColorScheme
        Theme.TERMINAL_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe TerminalTvManiacColorScheme
        Theme.AUTUMN_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe AutumnTvManiacColorScheme
        Theme.AQUA_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe AquaTvManiacColorScheme
        Theme.AMBER_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe AmberTvManiacColorScheme
        Theme.SNOW_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe SnowTvManiacColorScheme
        Theme.CRIMSON_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe CrimsonTvManiacColorScheme
        Theme.SYSTEM_THEME.toTvManiacColorScheme(isSystemInDarkTheme = true) shouldBe DarkTvManiacColorScheme
        Theme.SYSTEM_THEME.toTvManiacColorScheme(isSystemInDarkTheme = false) shouldBe LightTvManiacColorScheme
    }

    @Test
    fun `should keep the label colors given a light and a dark background`() {
        LightTvManiacColorScheme.greenLabel shouldBe LabelColors(container = Color(0xFFD7F2DF), content = Color(0xFF0B6B2E))
        DarkTvManiacColorScheme.greenLabel shouldBe LabelColors(container = Color(0xFF1E4A2C), content = Color(0xFF8BE3A4))
        LightTvManiacColorScheme.blueLabel shouldBe LabelColors(container = Color(0xFFDCE8FF), content = Color(0xFF1747B5))
        DarkTvManiacColorScheme.blueLabel shouldBe LabelColors(container = Color(0xFF233F70), content = Color(0xFFA9C7FF))
        LightTvManiacColorScheme.orangeLabel shouldBe LabelColors(container = Color(0xFFFFE6D1), content = Color(0xFF8F3D00))
        DarkTvManiacColorScheme.orangeLabel shouldBe LabelColors(container = Color(0xFF5A3413), content = Color(0xFFFFC08A))
    }

    @Test
    fun `should keep the scanline color given a theme with scanlines`() {
        Theme.TERMINAL_THEME.toScanlineConfiguration().color shouldBe Color(0xFF20C020)
        Theme.AMBER_THEME.toScanlineConfiguration().color shouldBe Color(0xFFFF8C00)
        Theme.SNOW_THEME.toScanlineConfiguration().color shouldBe Color.White
        Theme.CRIMSON_THEME.toScanlineConfiguration().color shouldBe Color(0xFFFF4D6A)
    }

    @Test
    fun `should keep the navigation bar scrims of AndroidX given a light and a dark theme`() {
        Color(navigationBarScrimOnLight) shouldBe Color(0xE6FFFFFF)
        Color(navigationBarScrimOnDark) shouldBe Color(0x801B1B1B)
    }
}
