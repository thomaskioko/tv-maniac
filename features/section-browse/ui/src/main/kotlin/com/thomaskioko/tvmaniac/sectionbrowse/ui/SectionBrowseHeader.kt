package com.thomaskioko.tvmaniac.sectionbrowse.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.min
import com.thomaskioko.tvmaniac.compose.components.GlassHeader
import com.thomaskioko.tvmaniac.compose.components.GlassHeaderDefaults
import com.thomaskioko.tvmaniac.compose.components.PosterPlaceholder
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionIcon

private const val HEIGHT_TO_WIDTH = 0.78f
private const val MAX_WINDOW_HEIGHT = 0.5f
private const val TITLE_LINES = 2

@Composable
internal fun SectionBrowseHeader(
    title: String,
    subtitle: String,
    icon: SectionIcon,
    imageUrl: String?,
    sidePadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        GlassHeader(
            imageUrl = imageUrl,
            modifier = Modifier
                .fillMaxWidth()
                .height(min(maxWidth * HEIGHT_TO_WIDTH, windowHeight * MAX_WINDOW_HEIGHT)),
            image = {
                PosterPlaceholder(modifier = Modifier.fillMaxSize())
                GlassHeaderDefaults.Image(imageUrl = imageUrl)
            },
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(sidePadding)
                    .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.small),
            ) {
                Icon(
                    imageVector = icon.imageVector,
                    contentDescription = null,
                    modifier = Modifier.size(TvManiacSpacing.xLarge),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = title,
                    modifier = Modifier
                        .padding(top = TvManiacSpacing.xxSmall)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    modifier = Modifier.padding(top = TvManiacSpacing.xxSmall),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val SectionIcon.imageVector: ImageVector
    get() = when (this) {
        SectionIcon.GENRE -> Icons.Outlined.TheaterComedy
        SectionIcon.MONTH -> Icons.Outlined.CalendarMonth
    }

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SectionBrowseHeaderPreview() {
    SectionBrowseHeader(
        title = "Trending Today",
        subtitle = "By genre",
        icon = SectionIcon.GENRE,
        imageUrl = null,
        sidePadding = PaddingValues(),
    )
}
