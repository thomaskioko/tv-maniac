package com.thomaskioko.tvmaniac.episodedetails.ui

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import coil.size.Precision
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags

internal const val BACKDROP_COVER_ALPHA = 0.86f
private const val BACKDROP_PIXELS = 48

@Composable
internal fun EpisodeBackdrop(
    page: EpisodePageModel?,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val isReduceMotion = rememberReduceMotionEnabled()
    val cover = MaterialTheme.colorScheme.background.copy(alpha = BACKDROP_COVER_ALPHA)

    Crossfade(
        targetState = page,
        modifier = modifier.fillMaxSize(),
        animationSpec = if (isReduceMotion) snap() else tween(FADE_MILLIS),
        label = "EpisodeBackdrop",
    ) { target ->
        val imageUrl = target?.imageUrl ?: return@Crossfade

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EpisodeDetailsTestTags.backdrop(target.id)),
        ) {
            AsyncImageComposable(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                requestBuilder = {
                    size(BACKDROP_PIXELS)
                        .precision(Precision.EXACT)
                        .memoryCacheKey("backdrop:$imageUrl")
                },
                blurContent = true,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cover),
            )
        }
    }
}
