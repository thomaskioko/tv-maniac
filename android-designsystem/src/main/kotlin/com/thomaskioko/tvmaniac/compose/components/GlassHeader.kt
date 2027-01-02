package com.thomaskioko.tvmaniac.compose.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens

public object GlassHeaderDefaults {
    public val BlurRadius: Dp = 28.dp
    public val SharpFade: ClosedFloatingPointRange<Float> = 0.52f..0.74f
    public val BlurredFade: ClosedFloatingPointRange<Float> = 0.56f..0.96f
    public val BlurredTintAlpha: Float = 0.35f
    public val ImageHeightToWidth: Float = 1.35f
    public val ImageMaxWindowHeight: Float = 2f / 3f
    public val LogoBottom: Float = 0.76f
    public val LogoWidth: Float = 0.7f
    public val LogoHeightToHeaderWidth: Float = 0.25f
    public val LogoFadeMillis: Int = TvManiacMotion.slowMillis
    public val ShadowRadius: Dp = 8.dp
    public val ShadowAlpha: Float = 0.45f
    public val TitleShadowAlpha: Float = 0.8f

    @Composable
    public fun imageHeight(width: Dp): Dp {
        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        return min(width * ImageHeightToWidth, windowHeight * ImageMaxWindowHeight)
    }

    @Composable
    public fun logoBottom(width: Dp): Dp = imageHeight(width) * LogoBottom

    @Composable
    public fun Image(imageUrl: String?, modifier: Modifier = Modifier) {
        AsyncImageComposable(
            model = imageUrl,
            contentDescription = null,
            modifier = modifier.fillMaxSize(),
            alignment = Alignment.TopCenter,
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
public fun GlassHeader(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    pageColor: Color = MaterialTheme.colorScheme.background,
    blurRadius: Dp = GlassHeaderDefaults.BlurRadius,
    sharpFade: ClosedFloatingPointRange<Float> = GlassHeaderDefaults.SharpFade,
    blurredFade: ClosedFloatingPointRange<Float> = GlassHeaderDefaults.BlurredFade,
    image: @Composable BoxScope.() -> Unit = { GlassHeaderDefaults.Image(imageUrl) },
    content: @Composable BoxScope.() -> Unit = {},
) {
    val hasBlurredCopy = imageUrl != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    BoxWithConstraints(modifier = modifier.background(pageColor)) {
        val imageArea = Modifier
            .fillMaxWidth()
            .height(if (constraints.hasFixedHeight) minHeight else GlassHeaderDefaults.imageHeight(maxWidth))

        if (hasBlurredCopy) {
            Box(modifier = imageArea.fadeOut(blurredFade)) {
                GlassHeaderDefaults.Image(
                    imageUrl = imageUrl,
                    modifier = Modifier.blur(blurRadius, BlurredEdgeTreatment.Rectangle),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pageColor.copy(alpha = GlassHeaderDefaults.BlurredTintAlpha)),
                )
            }
        }

        Box(
            modifier = imageArea.fadeOut(if (hasBlurredCopy) sharpFade else sharpFade.start..blurredFade.endInclusive),
            content = image,
        )

        content()
    }
}

private const val FADE_STEPS = 8

private fun Modifier.fadeOut(fade: ClosedFloatingPointRange<Float>): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val stops = Array(FADE_STEPS + 1) { step ->
            val progress = step / FADE_STEPS.toFloat()
            val position = fade.start + progress * (fade.endInclusive - fade.start)
            position to Color(ColorTokens.BLACK).copy(alpha = 1f - progress * progress * (3f - 2f * progress))
        }
        val mask = Brush.verticalGradient(*stops, startY = 0f, endY = size.height)
        onDrawWithContent {
            drawContent()
            drawRect(brush = mask, blendMode = BlendMode.DstIn)
        }
    }

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun GlassHeaderPreview() {
    GlassHeader(
        imageUrl = null,
        image = { PosterPlaceholder() },
        content = { Text(text = "Overview", modifier = Modifier.align(Alignment.BottomCenter)) },
    )
}
