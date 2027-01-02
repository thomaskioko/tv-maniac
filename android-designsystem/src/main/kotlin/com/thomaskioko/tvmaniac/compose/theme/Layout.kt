package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.design.tokens.BorderTokens
import com.thomaskioko.tvmaniac.design.tokens.ControlTokens
import com.thomaskioko.tvmaniac.design.tokens.ElevationTokens
import com.thomaskioko.tvmaniac.design.tokens.IconTokens
import com.thomaskioko.tvmaniac.design.tokens.LayoutTokens
import com.thomaskioko.tvmaniac.design.tokens.MotionTokens
import com.thomaskioko.tvmaniac.design.tokens.OpacityTokens
import com.thomaskioko.tvmaniac.design.tokens.SpacingTokens
import kotlin.math.roundToInt

/**
 * Current window width size class, provided once at the root from `calculateWindowSizeClass`.
 * Defaults to [WindowWidthSizeClass.Compact] for previews and tests.
 */
public val LocalWindowWidthSizeClass: ProvidableCompositionLocal<WindowWidthSizeClass> =
    staticCompositionLocalOf { WindowWidthSizeClass.Compact }

/**
 * Size multiplier for portrait poster cards, provided from the user's poster style preference.
 * Scales [Layout.posterWidth] and derives [Layout.posterColumns]. Defaults to 1.0 (Standard),
 * which reproduces the responsive base sizes exactly.
 */
public val LocalPosterWidthScale: ProvidableCompositionLocal<Float> =
    staticCompositionLocalOf { 1f }

/**
 * Size multiplier for landscape (16:9 backdrop) cards, provided from the user's poster style
 * preference. Scales [Layout.backdropCardWidth]. Defaults to 1.0 (Standard).
 */
public val LocalLandscapeWidthScale: ProvidableCompositionLocal<Float> =
    staticCompositionLocalOf { 1f }

/**
 * Corner radius applied to every poster, provided from the user's poster style preference.
 * Defaults to 0.dp (Sharp), reproducing the current square-cornered posters.
 */
public val LocalPosterCornerRadius: ProvidableCompositionLocal<Dp> =
    staticCompositionLocalOf { 0.dp }

public object Layout {
    public val bodyMargin: Dp
        @Composable @ReadOnlyComposable
        get() = when (LocalWindowWidthSizeClass.current) {
            WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_BODY_MARGIN.dp
            WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_BODY_MARGIN.dp
            else -> LayoutTokens.COMPACT_BODY_MARGIN.dp
        }

    public val gutter: Dp
        @Composable @ReadOnlyComposable
        get() = when (LocalWindowWidthSizeClass.current) {
            WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_GUTTER.dp
            WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_GUTTER.dp
            else -> LayoutTokens.COMPACT_GUTTER.dp
        }

    public val posterColumns: Int
        @Composable @ReadOnlyComposable
        get() {
            val base = when (LocalWindowWidthSizeClass.current) {
                WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_POSTER_COLUMNS
                WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_POSTER_COLUMNS
                else -> LayoutTokens.COMPACT_POSTER_COLUMNS
            }
            return (base / LocalPosterWidthScale.current).roundToInt().coerceAtLeast(1)
        }

    /**
     * Responsive poster width that ignores the user's poster size preference. Used by list-row
     * thumbnails and other fixed-layout surfaces that should not resize with the preference.
     */
    public val posterWidthFixed: Dp
        @Composable @ReadOnlyComposable
        get() = when (LocalWindowWidthSizeClass.current) {
            WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_POSTER_WIDTH.dp
            WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_POSTER_WIDTH.dp
            else -> LayoutTokens.COMPACT_POSTER_WIDTH.dp
        }

    public val posterWidth: Dp
        @Composable @ReadOnlyComposable
        get() = posterWidthFixed * LocalPosterWidthScale.current

    public val backdropCardWidth: Dp
        @Composable @ReadOnlyComposable
        get() {
            val base = when (LocalWindowWidthSizeClass.current) {
                WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_BACKDROP_CARD_WIDTH.dp
                WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_BACKDROP_CARD_WIDTH.dp
                else -> LayoutTokens.COMPACT_BACKDROP_CARD_WIDTH.dp
            }
            return base * LocalLandscapeWidthScale.current
        }

    public val castCardWidth: Dp
        @Composable @ReadOnlyComposable
        get() = when (LocalWindowWidthSizeClass.current) {
            WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_CAST_CARD_WIDTH.dp
            WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_CAST_CARD_WIDTH.dp
            else -> LayoutTokens.COMPACT_CAST_CARD_WIDTH.dp
        }

    /** Artwork width for compact list rows, matching the iOS `ImageDimens.compactThumbnailWidth`. */
    public val compactThumbnailWidth: Dp
        @Composable @ReadOnlyComposable
        get() = when (LocalWindowWidthSizeClass.current) {
            WindowWidthSizeClass.Medium -> LayoutTokens.MEDIUM_COMPACT_THUMBNAIL_WIDTH.dp
            WindowWidthSizeClass.Expanded -> LayoutTokens.EXPANDED_COMPACT_THUMBNAIL_WIDTH.dp
            else -> LayoutTokens.COMPACT_COMPACT_THUMBNAIL_WIDTH.dp
        }
}

/**
 * Fixed image tokens that do not depend on the window size class: aspect ratios (expressed as
 * width / height, matching `Modifier.aspectRatio` semantics) and hero/parallax heights.
 */
public object ImageDimens {
    public val PosterAspect: Float = LayoutTokens.IMAGE_POSTER_ASPECT
    public val BackdropAspect: Float = LayoutTokens.IMAGE_BACKDROP_ASPECT
    public val CastAspect: Float = LayoutTokens.IMAGE_CAST_ASPECT

    public val GridItemSpacing: Dp = LayoutTokens.IMAGE_GRID_ITEM_SPACING.dp

    public val HeroDefaultHeight: Dp = LayoutTokens.IMAGE_HERO_DEFAULT_HEIGHT.dp
    public val HeroShowDetailsHeight: Dp = LayoutTokens.IMAGE_HERO_SHOW_DETAILS_HEIGHT.dp
    public val HeroProfileHeight: Dp = LayoutTokens.IMAGE_HERO_PROFILE_HEIGHT.dp
    public val HeroCollapsedHeight: Dp = LayoutTokens.IMAGE_HERO_COLLAPSED_HEIGHT.dp
}

public object TvManiacSpacing {
    public val none: Dp = SpacingTokens.NONE.dp
    public val xxxSmall: Dp = SpacingTokens.XXX_SMALL.dp
    public val xxSmall: Dp = SpacingTokens.XX_SMALL.dp
    public val xSmall: Dp = SpacingTokens.X_SMALL.dp
    public val small: Dp = SpacingTokens.SMALL.dp
    public val medium: Dp = SpacingTokens.MEDIUM.dp
    public val large: Dp = SpacingTokens.LARGE.dp
    public val xLarge: Dp = SpacingTokens.X_LARGE.dp
    public val xxLarge: Dp = SpacingTokens.XX_LARGE.dp
    public val xxxLarge: Dp = SpacingTokens.XXX_LARGE.dp
}

public object TvManiacElevation {
    public val small: Dp = ElevationTokens.SMALL.dp
    public val medium: Dp = ElevationTokens.MEDIUM.dp
    public val large: Dp = ElevationTokens.LARGE.dp
}

public object TvManiacBorder {
    public val thin: Dp = BorderTokens.THIN.dp
    public val regular: Dp = BorderTokens.REGULAR.dp
    public val thick: Dp = BorderTokens.THICK.dp
}

public object TvManiacIconSize {
    public val small: Dp = IconTokens.SMALL.dp
    public val medium: Dp = IconTokens.MEDIUM.dp
    public val large: Dp = IconTokens.LARGE.dp
}

public object TvManiacControlSize {
    public val small: Dp = ControlTokens.SMALL.dp
    public val medium: Dp = ControlTokens.MEDIUM.dp
    public val large: Dp = ControlTokens.LARGE.dp
}

public object TvManiacOpacity {
    public val faint: Float = OpacityTokens.FAINT
    public val subtle: Float = OpacityTokens.SUBTLE
    public val light: Float = OpacityTokens.LIGHT
    public val half: Float = OpacityTokens.HALF
    public val muted: Float = OpacityTokens.MUTED
    public val strong: Float = OpacityTokens.STRONG
    public val heavy: Float = OpacityTokens.HEAVY
}

public object TvManiacMotion {
    public val fastMillis: Int = MotionTokens.FAST
    public val mediumMillis: Int = MotionTokens.MEDIUM
    public val slowMillis: Int = MotionTokens.SLOW
}
