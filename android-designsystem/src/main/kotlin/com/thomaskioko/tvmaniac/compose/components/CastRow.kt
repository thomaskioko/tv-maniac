package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private val RowHeight = 56.dp
private val PhotoSize = 40.dp
internal const val LARGE_FONT_SCALE = 1.5f

@Composable
public fun CastRow(
    profileUrl: String?,
    name: String,
    modifier: Modifier = Modifier,
    details: ImmutableList<String> = persistentListOf(),
    onClick: (() -> Unit)? = null,
) {
    val maxLines = if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) Int.MAX_VALUE else 1

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        AvatarComponent(imageUrl = profileUrl, size = PhotoSize)

        Column {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )

            val shownDetails = details.filter { it.isNotEmpty() }
            if (shownDetails.isNotEmpty()) {
                Text(
                    text = metadataWithAccentDots(shownDetails),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CastRowPreview() {
    Column {
        CastRow(
            profileUrl = "/loki.jpg",
            name = "Tom Hiddleston",
            details = persistentListOf("Loki", "12 Episodes"),
        )
        CastRow(
            profileUrl = null,
            name = "Kate Herron",
            details = persistentListOf("Director"),
        )
        CastRow(
            profileUrl = null,
            name = "Owen Wilson",
        )
    }
}
