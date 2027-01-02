package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.LocalPosterCornerRadius
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tilted columns of posters that drift up and down, and fade at the top and towards the bottom.
 *
 * The wall is decoration: it draws nothing for an empty [posterUrls], and screen readers skip it.
 * It stands still when the user disabled animations or when [LocalAutoAdvanceEnabled] is `false`.
 */
@Composable
public fun PosterWall(
    posterUrls: ImmutableList<String>,
    modifier: Modifier = Modifier,
) {
    if (posterUrls.isEmpty()) return

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .fadeEdges()
            .clearAndSetSemantics {},
    ) {
        val posterWidth = (maxWidth - TvManiacSpacing.small * (COLUMN_COUNT - 1)) / COLUMN_COUNT
        val posterStep = posterWidth / ImageType.Poster.aspect + TvManiacSpacing.small
        val isDrifting = !rememberReduceMotionEnabled() && LocalAutoAdvanceEnabled.current
        val drift = if (isDrifting) rememberDrift() else remember { mutableFloatStateOf(0f) }
        val scale = tiltScale(aspect = maxWidth / maxHeight)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = TILT_DEGREES
                    scaleX = scale
                    scaleY = scale
                },
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        ) {
            repeat(COLUMN_COUNT) { column ->
                PosterColumn(
                    posterUrls = remember(posterUrls) { posterUrls.forColumn(column) },
                    posterStep = posterStep,
                    wallHeight = this@BoxWithConstraints.maxHeight,
                    column = column,
                    drift = drift,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PosterColumn(
    posterUrls: ImmutableList<String>,
    posterStep: Dp,
    wallHeight: Dp,
    column: Int,
    drift: State<Float>,
    modifier: Modifier = Modifier,
) {
    val posterCount = posterUrls.size + ceil(wallHeight / posterStep).toInt()

    Column(
        modifier = modifier
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
            .graphicsLayer {
                val step = (size.height + TvManiacSpacing.small.roundToPx()) / posterCount
                val distance = if (column % 2 == 0) drift.value.dp.toPx() else -drift.value.dp.toPx()
                translationY = -(column * COLUMN_SHIFT * step + distance).mod(step * posterUrls.size)
            },
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        repeat(posterCount) { index ->
            AsyncImageComposable(
                model = posterUrls[index % posterUrls.size],
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(LocalPosterCornerRadius.current),
                    ),
                shape = RoundedCornerShape(LocalPosterCornerRadius.current),
                aspectRatio = ImageType.Poster.aspect,
                contentScale = ContentScale.Crop,
                requestBuilder = { crossfade(true) },
            )
        }
    }
}

@Composable
private fun rememberDrift(): State<Float> =
    rememberInfiniteTransition(label = "PosterWall").animateFloat(
        initialValue = 0f,
        targetValue = DRIFT_DP_PER_SECOND * DRIFT_SECONDS,
        animationSpec = infiniteRepeatable(tween(durationMillis = DRIFT_SECONDS * 1000, easing = LinearEasing)),
        label = "PosterDrift",
    )

private fun tiltScale(aspect: Float): Float {
    val angle = Math.toRadians(abs(TILT_DEGREES).toDouble()).toFloat()
    return cos(angle) + sin(angle) * maxOf(aspect, 1 / aspect)
}

private fun Modifier.fadeEdges(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(ColorTokens.BLACK).copy(alpha = 0.4f),
                0.2f to Color(ColorTokens.BLACK).copy(alpha = 0.9f),
                0.55f to Color(ColorTokens.BLACK).copy(alpha = 0.8f),
                0.8f to Color(ColorTokens.BLACK).copy(alpha = 0.12f),
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

private fun List<String>.forColumn(column: Int): ImmutableList<String> =
    filterIndexed { index, _ -> index % COLUMN_COUNT == column }.ifEmpty { this }.toImmutableList()

private const val COLUMN_COUNT = 4
private const val COLUMN_SHIFT = 1.3f
private const val DRIFT_DP_PER_SECOND = 12f
private const val DRIFT_SECONDS = 3600
private const val TILT_DEGREES = -6f

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterWallPreview() {
    PosterWall(
        posterUrls = List(12) { "poster $it" }.toImmutableList(),
        modifier = Modifier.fillMaxWidth().height(360.dp),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterWallEmptyPreview() {
    PosterWall(posterUrls = persistentListOf())
}
