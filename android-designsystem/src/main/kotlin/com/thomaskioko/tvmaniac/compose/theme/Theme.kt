package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ScanlineOverlay
import com.thomaskioko.tvmaniac.compose.components.toScanlineConfiguration
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens
import com.thomaskioko.tvmaniac.design.tokens.ThemeColors
import com.thomaskioko.tvmaniac.design.tokens.Themes

public val LightColorScheme: ColorScheme = Themes.light.toMaterialColorScheme(lightColorScheme())
public val DarkColorScheme: ColorScheme = Themes.dark.toMaterialColorScheme(darkColorScheme())
public val TerminalColorScheme: ColorScheme = Themes.terminal.toMaterialColorScheme(darkColorScheme())
public val AutumnColorScheme: ColorScheme = Themes.autumn.toMaterialColorScheme(lightColorScheme())
public val AquaColorScheme: ColorScheme = Themes.aqua.toMaterialColorScheme(darkColorScheme())
public val AmberColorScheme: ColorScheme = Themes.amber.toMaterialColorScheme(darkColorScheme())
public val SnowColorScheme: ColorScheme = Themes.snow.toMaterialColorScheme(darkColorScheme())
public val CrimsonColorScheme: ColorScheme = Themes.crimson.toMaterialColorScheme(darkColorScheme())

private fun ThemeColors.toMaterialColorScheme(base: ColorScheme): ColorScheme = base.copy(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    error = Color(error),
    background = Color(background),
    onBackground = Color(onBackground),
    surface = Color(surface),
    onSurface = Color(onSurface),
    surfaceVariant = Color(surfaceVariant),
    onSurfaceVariant = Color(onSurfaceVariant),
    outline = Color(outline),
    surfaceTint = Color(primary),
)

public fun Theme.toColorScheme(isSystemInDarkTheme: Boolean): ColorScheme = when (this) {
    Theme.LIGHT_THEME -> LightColorScheme
    Theme.DARK_THEME -> DarkColorScheme
    Theme.TERMINAL_THEME -> TerminalColorScheme
    Theme.AUTUMN_THEME -> AutumnColorScheme
    Theme.AQUA_THEME -> AquaColorScheme
    Theme.AMBER_THEME -> AmberColorScheme
    Theme.SNOW_THEME -> SnowColorScheme
    Theme.CRIMSON_THEME -> CrimsonColorScheme
    Theme.SYSTEM_THEME -> if (isSystemInDarkTheme) DarkColorScheme else LightColorScheme
}

@Immutable
public data class LabelColors(
    public val container: Color,
    public val content: Color,
)

@Immutable
public data class TvManiacColorScheme(
    public val material: ColorScheme,
    public val accent: Color,
    public val onAccent: Color,
    public val buttonBackground: Color,
    public val onButtonBackground: Color,
    public val success: Color,
    public val onSuccess: Color,
    public val syncing: Color,
    public val grey: Color,
    public val placeholder: Color,
    public val pageIndicator: Color,
    public val shadow: Color,
    public val scrim: Color,
    public val onScrim: Color,
    public val onError: Color,
    public val pill: Color? = null,
    public val onPill: Color? = null,
) {
    public val greenLabel: LabelColors get() = if (isLight) greenLabelOnLight else greenLabelOnDark
    public val blueLabel: LabelColors get() = if (isLight) blueLabelOnLight else blueLabelOnDark
    public val orangeLabel: LabelColors get() = if (isLight) orangeLabelOnLight else orangeLabelOnDark

    private val isLight: Boolean get() = material.background.luminance() > 0.5f
}

public val LightTvManiacColorScheme: TvManiacColorScheme = Themes.light.toTvManiacColorScheme(LightColorScheme)
public val DarkTvManiacColorScheme: TvManiacColorScheme = Themes.dark.toTvManiacColorScheme(DarkColorScheme)
public val TerminalTvManiacColorScheme: TvManiacColorScheme = Themes.terminal.toTvManiacColorScheme(TerminalColorScheme)
public val AutumnTvManiacColorScheme: TvManiacColorScheme = Themes.autumn.toTvManiacColorScheme(AutumnColorScheme)
public val AquaTvManiacColorScheme: TvManiacColorScheme = Themes.aqua.toTvManiacColorScheme(AquaColorScheme)
public val AmberTvManiacColorScheme: TvManiacColorScheme = Themes.amber.toTvManiacColorScheme(AmberColorScheme)
public val SnowTvManiacColorScheme: TvManiacColorScheme = Themes.snow.toTvManiacColorScheme(SnowColorScheme)
public val CrimsonTvManiacColorScheme: TvManiacColorScheme = Themes.crimson.toTvManiacColorScheme(CrimsonColorScheme)

private fun ThemeColors.toTvManiacColorScheme(material: ColorScheme): TvManiacColorScheme = TvManiacColorScheme(
    material = material,
    accent = Color(accent),
    onAccent = Color(onAccent),
    buttonBackground = Color(buttonBackground),
    onButtonBackground = Color(onButtonBackground),
    success = Color(ColorTokens.SUCCESS),
    onSuccess = Color(ColorTokens.ON_SUCCESS),
    syncing = Color(ColorTokens.SYNCING),
    grey = Color(ColorTokens.GREY),
    placeholder = Color(ColorTokens.PLACEHOLDER),
    pageIndicator = Color(ColorTokens.PAGE_INDICATOR),
    shadow = Color(ColorTokens.SHADOW),
    scrim = Color(ColorTokens.SCRIM),
    onScrim = Color(ColorTokens.ON_SCRIM),
    onError = Color(onError),
)

internal fun Theme.toTvManiacColorScheme(isSystemInDarkTheme: Boolean): TvManiacColorScheme = when (this) {
    Theme.LIGHT_THEME -> LightTvManiacColorScheme
    Theme.DARK_THEME -> DarkTvManiacColorScheme
    Theme.TERMINAL_THEME -> TerminalTvManiacColorScheme
    Theme.AUTUMN_THEME -> AutumnTvManiacColorScheme
    Theme.AQUA_THEME -> AquaTvManiacColorScheme
    Theme.AMBER_THEME -> AmberTvManiacColorScheme
    Theme.SNOW_THEME -> SnowTvManiacColorScheme
    Theme.CRIMSON_THEME -> CrimsonTvManiacColorScheme
    Theme.SYSTEM_THEME -> if (isSystemInDarkTheme) DarkTvManiacColorScheme else LightTvManiacColorScheme
}

internal val LocalTvManiacColorScheme: ProvidableCompositionLocal<TvManiacColorScheme> =
    staticCompositionLocalOf { LightTvManiacColorScheme }

@Composable
public fun TvManiacTheme(
    appTheme: Theme = Theme.SYSTEM_THEME,
    windowWidthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    fontSizePercent: Int = 100,
    posterWidthScale: Float = 1f,
    landscapeWidthScale: Float = 1f,
    posterCornerRadius: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val isSystemDark = isSystemInDarkTheme()
    val colorScheme = appTheme.toColorScheme(isSystemDark)
    val tvManiacColorScheme = appTheme.toTvManiacColorScheme(isSystemDark)
    val backgroundTheme = BackgroundTheme(
        color = colorScheme.surface,
        tonalElevation = 2.dp,
    )
    val scanlineConfig = appTheme.toScanlineConfiguration()
    val density = LocalDensity.current
    val scaledDensity = Density(
        density = density.density,
        fontScale = density.fontScale * fontSizePercent / 100f,
    )

    CompositionLocalProvider(
        LocalBackgroundTheme provides backgroundTheme,
        LocalWindowWidthSizeClass provides windowWidthSizeClass,
        LocalDensity provides scaledDensity,
        LocalPosterWidthScale provides posterWidthScale,
        LocalLandscapeWidthScale provides landscapeWidthScale,
        LocalPosterCornerRadius provides posterCornerRadius,
        LocalTvManiacColorScheme provides tvManiacColorScheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tvManiacTypography(),
            shapes = tvManiacShapes,
        ) {
            Box {
                content()
                ScanlineOverlay(configuration = scanlineConfig)
            }
        }
    }
}

public object TvManiacTheme {
    public val colorScheme: TvManiacColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalTvManiacColorScheme.current
}
