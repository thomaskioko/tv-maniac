package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.PosterPlaceholder
import com.thomaskioko.tvmaniac.compose.components.TextLoadingItem
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_providers
import com.thomaskioko.tvmaniac.i18n.title_providers_label
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ProviderModel
import com.thomaskioko.tvmaniac.presenter.showdetails.providers.ShowDetailsProvidersPresenter
import com.thomaskioko.tvmaniac.presenter.showdetails.providers.ShowDetailsProvidersState
import com.thomaskioko.tvmaniac.showdetails.ui.previewProvidersState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags

internal const val CARD_FILL_ALPHA = 0.06f
private const val CARD_BORDER_ALPHA = 0.10f
internal const val SECONDARY_TEXT_ALPHA = 0.70f

private val CardMinWidth = 200.dp
private val CardMinHeight = 67.dp
private val CardBorderWidth = 1.dp
private val LogoSize = 44.dp

@Composable
public fun ShowDetailsProvidersSection(presenter: ShowDetailsProvidersPresenter) {
    val state by presenter.state.collectAsState()
    ShowDetailsProvidersSection(state = state)
}

@Composable
internal fun ShowDetailsProvidersSection(state: ShowDetailsProvidersState) {
    if (state.providers.isEmpty()) return

    val context = LocalContext.current

    Spacer(modifier = Modifier.height(TvManiacSpacing.xSmall))

    TextLoadingItem(
        title = MR.strings.title_providers.resolve(context),
        modifier = Modifier.semantics(mergeDescendants = true) { heading() },
    ) {
        BoxWithConstraints {
            val maxCardWidth = maxWidth - TvManiacSpacing.medium * 2

            LazyRow(
                modifier = Modifier.testTag(ShowDetailsTestTags.WATCH_PROVIDERS_SECTION_TEST_TAG),
                contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
            ) {
                items(
                    items = state.providers,
                    key = { it.id },
                    contentType = { "WatchProvider" },
                ) { provider ->
                    WatchProviderCard(
                        provider = provider,
                        modifier = Modifier
                            .animateItem()
                            .widthIn(max = maxCardWidth),
                    )
                }
            }
        }

        Text(
            text = MR.strings.title_providers_label.resolve(context),
            modifier = Modifier.padding(
                start = TvManiacSpacing.medium,
                top = TvManiacSpacing.small,
                end = TvManiacSpacing.medium,
                bottom = TvManiacSpacing.medium,
            ),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_TEXT_ALPHA),
        )
    }
}

@Composable
private fun WatchProviderCard(
    provider: ProviderModel,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.large
    val onSurface = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier
            .testTag(ShowDetailsTestTags.watchProviderCard(provider.id))
            .semantics(mergeDescendants = true) {}
            .widthIn(min = CardMinWidth)
            .heightIn(min = CardMinHeight)
            .border(CardBorderWidth, onSurface.copy(alpha = CARD_BORDER_ALPHA), shape)
            .padding(CardBorderWidth)
            .background(onSurface.copy(alpha = CARD_FILL_ALPHA), shape)
            .padding(horizontal = TvManiacSpacing.small - CardBorderWidth, vertical = TvManiacSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .testTag(ShowDetailsTestTags.WATCH_PROVIDER_LOGO_TEST_TAG)
                .size(LogoSize)
                .clip(MaterialTheme.shapes.medium),
        ) {
            PosterPlaceholder(imageSize = TvManiacSpacing.large)
            AsyncImageComposable(
                model = provider.logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(modifier = Modifier.width(TvManiacSpacing.small))

        Column {
            Text(
                text = provider.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = provider.offerLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Normal,
                color = onSurface.copy(alpha = SECONDARY_TEXT_ALPHA),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsProvidersSectionPreview() {
    Column {
        ShowDetailsProvidersSection(state = previewProvidersState)
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WatchProviderCardPreview() {
    WatchProviderCard(provider = previewProvidersState.providers.first())
}
