package com.thomaskioko.tvmaniac.compose.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.load
import coil.request.ImageRequest
import com.flaviofaria.kenburnsview.KenBurnsView
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.util.blurEffect
import kotlin.math.absoluteValue

@Composable
public fun AsyncImageComposable(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    border: BorderStroke? = null,
    aspectRatio: Float? = null,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State = AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    requestBuilder: (ImageRequest.Builder.() -> ImageRequest.Builder)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
    blurContent: Boolean = false,
) {
    AsyncImage(
        model = requestBuilder?.let { builder ->
            when (model) {
                is ImageRequest -> model.newBuilder()
                else -> ImageRequest.Builder(LocalContext.current).data(model)
            }
                .builder()
                .build()
        } ?: model,
        contentDescription = contentDescription,
        modifier = modifier
            .then(if (aspectRatio != null) Modifier.aspectRatio(aspectRatio) else Modifier)
            .blurEffect(blurContent)
            .clip(shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier),
        transform = transform,
        onState = onState,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
    )
}

@Composable
public fun KenBurnsViewImage(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val kenBuns = remember { KenBurnsView(context) }

    Box(modifier = modifier) {
        PosterPlaceholder(modifier = Modifier.fillMaxSize())

        AndroidView(
            factory = { kenBuns },
            modifier = Modifier.fillMaxSize(),
        ) { it.load(imageUrl) }
    }
}

@Composable
public fun ParallaxCarouselImage(
    state: PagerState,
    currentPage: Int,
    imageUrl: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    overlayContent: @Composable () -> Unit = {},
) {
    val density = LocalDensity.current
    val screenWidth = with(density) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }

    GlassHeader(
        imageUrl = imageUrl,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val currentPageOffset = calculatePageOffset(state, currentPage)
                scaleX = lerp(0.8f, 1f, 1f - currentPageOffset.absoluteValue)
                translationX = lerp(100f, 0f, 1f - currentPageOffset)
            }
            .clip(shape),
        image = {
            val placeholderMoves = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            if (!placeholderMoves) {
                PosterPlaceholder()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val currentPageOffset = calculatePageOffset(state, currentPage)
                        val parallaxOffset = currentPageOffset * screenWidth * 2f
                        translationX = lerp(10f, 0f, 1f - currentPageOffset) + parallaxOffset.value
                    },
            ) {
                if (placeholderMoves) {
                    PosterPlaceholder()
                }
                GlassHeaderDefaults.Image(imageUrl)
            }
        },
    ) {
        overlayContent()
    }
}

private fun calculatePageOffset(state: PagerState, currentPage: Int): Float {
    return (state.currentPage + state.currentPageOffsetFraction - currentPage).coerceIn(-1f, 1f)
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ParallaxCarouselImagePreview() {
    val pagerState = rememberPagerState(pageCount = { 3 })
    ParallaxCarouselImage(
        state = pagerState,
        currentPage = 0,
        imageUrl = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun KenBurnsViewImagePreview() {
    KenBurnsViewImage(
        imageUrl = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
    )
}
