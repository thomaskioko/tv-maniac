package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.animation.core.InfiniteTransition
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
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.ceil

/**
 * Tilted columns of posters that drift up and down and fade out towards the bottom.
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
            .fadeToBottom()
            .clearAndSetSemantics {},
    ) {
        val posterWidth = (maxWidth - TvManiacSpacing.xSmall * (COLUMN_COUNT - 1)) / COLUMN_COUNT
        val posterStep = posterWidth / ImageType.Poster.aspect + TvManiacSpacing.xSmall
        val isDrifting = !rememberReduceMotionEnabled() && LocalAutoAdvanceEnabled.current
        val transition = if (isDrifting) rememberInfiniteTransition(label = "PosterWall") else null

        Row(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = TILT_DEGREES
                    scaleX = TILT_SCALE
                    scaleY = TILT_SCALE
                },
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            repeat(COLUMN_COUNT) { column ->
                PosterColumn(
                    posterUrls = remember(posterUrls) { posterUrls.forColumn(column) },
                    posterStep = posterStep,
                    wallHeight = this@BoxWithConstraints.maxHeight,
                    column = column,
                    transition = transition,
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
    transition: InfiniteTransition?,
    modifier: Modifier = Modifier,
) {
    val loopHeight = posterStep * posterUrls.size
    val progress = transition.driftProgress(loopHeight)
    val posterCount = posterUrls.size + ceil(wallHeight / posterStep).toInt()

    Column(
        modifier = modifier
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
            .graphicsLayer {
                val shift = (progress.value + column * COLUMN_SHIFT) % 1f
                translationY = -loopHeight.toPx() * if (column % 2 == 0) shift else 1f - shift
            },
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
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
private fun InfiniteTransition?.driftProgress(loopHeight: Dp): State<Float> =
    this?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = (loopHeight.value / DRIFT_DP_PER_SECOND * 1000).toInt(), easing = LinearEasing),
        ),
        label = "PosterDrift",
    ) ?: remember { mutableFloatStateOf(0f) }

private fun Modifier.fadeToBottom(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                0.45f to Color.Black.copy(alpha = 0.85f),
                0.7f to Color.Black.copy(alpha = 0.12f),
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

private fun List<String>.forColumn(column: Int): ImmutableList<String> =
    filterIndexed { index, _ -> index % COLUMN_COUNT == column }.ifEmpty { this }.toImmutableList()

private const val COLUMN_COUNT = 4
private const val COLUMN_SHIFT = 0.3f
private const val DRIFT_DP_PER_SECOND = 12f
private const val TILT_DEGREES = 12f
private const val TILT_SCALE = 1.3f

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
