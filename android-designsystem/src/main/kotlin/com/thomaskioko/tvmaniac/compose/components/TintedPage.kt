package com.thomaskioko.tvmaniac.compose.components

import android.content.Context
import androidx.collection.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.thomaskioko.tvmaniac.compose.theme.LocalBackgroundTheme
import com.thomaskioko.tvmaniac.compose.theme.LocalTvManiacColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.core.theme.api.PageTint
import com.thomaskioko.tvmaniac.core.theme.api.PageTintPicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SAVED_TINTS = 32
private const val SAMPLE_WIDTH = 48
private const val SAMPLE_HEIGHT = 72

private data class TintKey(val imageUrl: String, val isDark: Boolean)

private val savedTints = LruCache<TintKey, PageTint>(SAVED_TINTS)

@Composable
public fun TintedPage(
    imageUrl: String?,
    content: @Composable () -> Unit,
) {
    TintedPage(imageUrl = imageUrl, pickTint = PageTintPicker::pick, content = content)
}

@Composable
internal fun TintedPage(
    imageUrl: String?,
    pickTint: (IntArray, Boolean) -> PageTint?,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val theme = MaterialTheme.colorScheme
    val isDark = theme.background.luminance() <= 0.5f
    val tintKey = imageUrl?.let { TintKey(it, isDark) }
    var loaded by remember { mutableStateOf<Pair<TintKey, PageTint>?>(null) }

    LaunchedEffect(tintKey) {
        loaded = tintKey?.let {
            val tint = savedTints[it]
                ?: loadTint(context = context, key = it, pickTint = pickTint)?.also { picked -> savedTints.put(it, picked) }
            tint?.let { picked -> it to picked }
        }
    }

    val tint = tintKey?.let { savedTints[it] ?: loaded?.takeIf { (shown, _) -> shown.isDark == isDark }?.second }
    val animationSpec = if (rememberReduceMotionEnabled()) snap<Color>() else tween(TvManiacMotion.slowMillis)
    val targetColors = remember(theme, tint) { (tint?.let(theme::tinted) ?: theme).pageColors() + theme.pillColors(tint) }
    val pageColors = key(isDark) {
        targetColors.map { animateColorAsState(targetValue = it, animationSpec = animationSpec, label = "pageTint").value }
    }
    val colorScheme = remember(theme, pageColors) { theme.withPageColors(pageColors) }
    val tvManiacColors = LocalTvManiacColorScheme.current
    val pill = pageColors[pageColors.lastIndex - 1].takeIf { tint != null }
    val onPill = pageColors.last().takeIf { tint != null }
    val background = LocalBackgroundTheme.current

    CompositionLocalProvider(
        LocalTvManiacColorScheme provides remember(tvManiacColors, colorScheme, pill, onPill) {
            tvManiacColors.copy(material = colorScheme, pill = pill, onPill = onPill)
        },
        LocalBackgroundTheme provides background.copy(color = colorScheme.surface),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography,
            content = content,
        )
    }
}

private suspend fun loadTint(
    context: Context,
    key: TintKey,
    pickTint: (IntArray, Boolean) -> PageTint?,
): PageTint? {
    val request = ImageRequest.Builder(context)
        .data(key.imageUrl)
        .size(SAMPLE_WIDTH, SAMPLE_HEIGHT)
        .allowHardware(false)
        .memoryCachePolicy(CachePolicy.DISABLED)
        .build()
    val loadedImage = context.imageLoader.execute(request) as? SuccessResult ?: return null

    return withContext(Dispatchers.Default) {
        val pixels = IntArray(SAMPLE_WIDTH * SAMPLE_HEIGHT)
        loadedImage.drawable.toBitmap(SAMPLE_WIDTH, SAMPLE_HEIGHT)
            .getPixels(pixels, 0, SAMPLE_WIDTH, 0, 0, SAMPLE_WIDTH, SAMPLE_HEIGHT)
        pickTint(pixels, key.isDark)
    }
}

private fun ColorScheme.tinted(tint: PageTint): ColorScheme {
    val background = Color(tint.background)
    val surface = Color(tint.surface)
    return copy(
        background = background,
        surface = surface,
        surfaceVariant = Color(tint.surfaceVariant),
        surfaceDim = background,
        surfaceBright = surface,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
    )
}

private fun ColorScheme.pillColors(tint: PageTint?): List<Color> = listOf(
    tint?.let { Color(it.pill) } ?: secondary.copy(alpha = TvManiacOpacity.faint).compositeOver(background),
    tint?.let { Color(it.onPill) } ?: secondary,
)

private fun ColorScheme.pageColors(): List<Color> = listOf(
    background,
    surface,
    surfaceVariant,
    surfaceDim,
    surfaceBright,
    surfaceContainerLowest,
    surfaceContainerLow,
    surfaceContainer,
    surfaceContainerHigh,
    surfaceContainerHighest,
)

private fun ColorScheme.withPageColors(colors: List<Color>): ColorScheme = copy(
    background = colors[0],
    surface = colors[1],
    surfaceVariant = colors[2],
    surfaceDim = colors[3],
    surfaceBright = colors[4],
    surfaceContainerLowest = colors[5],
    surfaceContainerLow = colors[6],
    surfaceContainer = colors[7],
    surfaceContainerHigh = colors[8],
    surfaceContainerHighest = colors[9],
)

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TintedPagePreview() {
    TintedPage(imageUrl = null) {
        Scaffold { innerPadding ->
            Text(
                text = "Overview",
                modifier = Modifier.padding(innerPadding),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
