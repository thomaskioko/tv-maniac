package com.thomaskioko.tvmaniac.episodedetails.ui

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Scale
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.compose.util.blurEffect
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags

private const val BACKDROP_COVER_ALPHA = 0.86f
private const val DARK_BACKDROP_COVER_ALPHA = 0.76f
private const val BACKDROP_PIXELS = 48

private class Backdrop(val page: EpisodePageModel, val image: ImageBitmap)

internal val ColorScheme.backdropCover: Color
    get() = if (isDarkTheme) scrim.copy(alpha = DARK_BACKDROP_COVER_ALPHA) else background.copy(alpha = BACKDROP_COVER_ALPHA)

@Composable
internal fun EpisodeBackdrop(
    page: EpisodePageModel?,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val isReduceMotion = rememberReduceMotionEnabled()
    val cover = MaterialTheme.colorScheme.backdropCover
    val context = LocalContext.current
    var shown by remember { mutableStateOf<Backdrop?>(null) }

    LaunchedEffect(page) {
        if (page == null || page == shown?.page) return@LaunchedEffect

        val result = page.imageUrl?.let { url -> context.imageLoader.execute(context.backdropRequest(url)) }
        val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
        shown = bitmap?.let { Backdrop(page, it.asImageBitmap()) }
    }

    Crossfade(
        targetState = shown,
        modifier = modifier.fillMaxSize(),
        animationSpec = if (isReduceMotion) snap() else tween(FADE_MILLIS),
        label = "EpisodeBackdrop",
    ) { target ->
        if (target == null) return@Crossfade

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EpisodeDetailsTestTags.backdrop(target.page.id)),
        ) {
            Image(
                bitmap = target.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blurEffect(true),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cover),
            )
        }
    }
}

private fun Context.backdropRequest(url: String): ImageRequest =
    ImageRequest.Builder(this)
        .data(url)
        .size(BACKDROP_PIXELS)
        .scale(Scale.FILL)
        .precision(Precision.EXACT)
        .memoryCachePolicy(CachePolicy.DISABLED)
        .build()
