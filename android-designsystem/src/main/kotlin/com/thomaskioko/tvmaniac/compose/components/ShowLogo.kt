package com.thomaskioko.tvmaniac.compose.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.decode.DataSource
import coil.request.ImageRequest
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens

@Composable
public fun ShowLogo(
    title: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = TvManiacTheme.colorScheme.onScrim,
    maxLines: Int = 2,
) {
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotionEnabled()
    val shadowColor = Color(ColorTokens.BLACK).copy(alpha = GlassHeaderDefaults.ShadowAlpha)
    val shadowRadius = with(LocalDensity.current) { GlassHeaderDefaults.ShadowRadius.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(GlassHeaderDefaults.LogoWidth)
            .wrapContentWidth()
            .aspectRatio(GlassHeaderDefaults.LogoWidth / GlassHeaderDefaults.LogoHeightToHeaderWidth)
            .then(
                if (title.isEmpty()) {
                    Modifier
                } else {
                    Modifier.semantics(mergeDescendants = true) {
                        contentDescription = title
                        heading()
                    }
                },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val painter = rememberAsyncImagePainter(
            model = remember(context, logoUrl, constraints) {
                ImageRequest.Builder(context)
                    .data(logoUrl)
                    .size(constraints.maxWidth.coerceAtLeast(1), constraints.maxHeight.coerceAtLeast(1))
                    .crossfade(false)
                    .build()
            },
            contentScale = ContentScale.Fit,
        )
        val logo = painter.state as? AsyncImagePainter.State.Success
        val showsAtOnce = reduceMotion || logo?.result?.dataSource == DataSource.MEMORY_CACHE
        val fade by animateFloatAsState(
            targetValue = if (logo != null) 1f else 0f,
            animationSpec = tween(GlassHeaderDefaults.LogoFadeMillis),
            label = "logoFade",
        )
        val alpha = if (logo != null && showsAtOnce) 1f else fade

        if (logo == null) {
            Text(
                text = title,
                modifier = Modifier
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .clearAndSetSemantics {},
                style = textStyle.copy(
                    shadow = Shadow(
                        color = Color(ColorTokens.BLACK).copy(alpha = GlassHeaderDefaults.TitleShadowAlpha),
                        offset = Offset.Zero,
                        blurRadius = shadowRadius,
                    ),
                ),
                color = color,
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (logo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(GlassHeaderDefaults.ShadowRadius, BlurredEdgeTreatment.Unbounded),
                alignment = Alignment.BottomCenter,
                contentScale = ContentScale.Fit,
                alpha = alpha,
                colorFilter = ColorFilter.tint(shadowColor),
            )
        }

        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            alignment = Alignment.BottomCenter,
            contentScale = ContentScale.Fit,
            alpha = alpha,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowLogoPreview() {
    ShowLogo(
        title = "Gravity Falls",
        logoUrl = null,
        color = MaterialTheme.colorScheme.onBackground,
    )
}
