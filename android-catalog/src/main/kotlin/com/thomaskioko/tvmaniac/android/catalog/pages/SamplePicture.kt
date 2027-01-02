package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.android.catalog.R
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.Layout

@Composable
internal fun SamplePicture(
    width: Dp = Layout.compactThumbnailWidth,
    overlay: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .width(width)
            .aspectRatio(ImageDimens.PosterAspect),
    ) {
        Image(
            painter = painterResource(R.drawable.sample_poster),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        overlay()
    }
}
