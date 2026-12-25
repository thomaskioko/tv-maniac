package com.thomaskioko.tvmaniac.personsheet.ui

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.CastPlaceholder
import com.thomaskioko.tvmaniac.compose.components.ExpandingText
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ScrimButton
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.metadataWithAccentDots
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetAction
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetPresenter
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetState
import com.thomaskioko.tvmaniac.personsheet.presenter.model.PersonShowModel
import com.thomaskioko.tvmaniac.testtags.personsheet.PersonSheetTestTags
import io.github.thomaskioko.codegen.annotations.SheetUi
import kotlinx.collections.immutable.ImmutableList

private const val PHOTO_MAX_HEIGHT_FRACTION = 0.65f
private const val BIOGRAPHY_LINES = 6
private const val LARGE_FONT_SCALE = 1.5f
private val FaceAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = -0.5f)

@SheetUi(presenter = PersonSheetPresenter::class, parentScope = ActivityScope::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun PersonSheet(
    presenter: PersonSheetPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    ModalBottomSheet(
        onDismissRequest = { presenter.dispatch(PersonSheetAction.Dismissed) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null,
        modifier = modifier,
    ) {
        PersonSheet(state = state, onAction = presenter::dispatch)
    }
}

@Composable
internal fun PersonSheet(
    state: PersonSheetState,
    onAction: (PersonSheetAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag(PersonSheetTestTags.SHEET_TEST_TAG),
    ) {
        if (state.name.isNotEmpty()) {
            PersonContent(
                state = state,
                photoHeight = min(maxWidth / ImageType.Cast.aspect, maxHeight * PHOTO_MAX_HEIGHT_FRACTION),
                onAction = onAction,
            )
        } else {
            if (state.isLoading) LoadingIndicator()
            CloseButton(
                label = state.closeLabel,
                onClick = { onAction(PersonSheetAction.Dismissed) },
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }

        key(state.message?.id) {
            TvManiacSnackBarHost(
                message = state.message?.message,
                messageId = state.message?.id,
                persistent = state.name.isEmpty(),
                alignment = Alignment.BottomCenter,
                modifier = Modifier.matchParentSize(),
                onDismiss = { state.message?.let { onAction(PersonSheetAction.MessageShown(it.id)) } },
            )
        }
    }
}

@Composable
private fun PersonContent(
    state: PersonSheetState,
    photoHeight: Dp,
    onAction: (PersonSheetAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        PersonPhoto(
            profileUrl = state.profileUrl,
            height = photoHeight,
            closeLabel = state.closeLabel,
            onCloseClicked = { onAction(PersonSheetAction.Dismissed) },
        )

        Text(
            text = state.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(horizontal = TvManiacSpacing.medium)
                .testTag(PersonSheetTestTags.NAME_TEST_TAG)
                .semantics { heading() },
        )

        val roleLine = listOfNotNull(state.roleInShow, state.episodesInShow).filter { it.isNotEmpty() }
        if (roleLine.isNotEmpty()) {
            Text(
                text = metadataWithAccentDots(roleLine),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
            )
        }

        state.bornLine?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
            )
        }

        state.biography?.takeIf { it.isNotBlank() }?.let {
            ExpandingText(
                text = it,
                collapsedMaxLines = BIOGRAPHY_LINES,
                expandLabel = state.showMoreLabel,
                collapseLabel = state.showLessLabel,
                modifier = Modifier
                    .padding(horizontal = TvManiacSpacing.medium)
                    .testTag(PersonSheetTestTags.BIOGRAPHY_TEST_TAG),
            )
        }

        if (state.otherShows.isNotEmpty()) {
            OtherShows(
                title = state.otherShowsTitle,
                shows = state.otherShows,
                onShowClicked = { onAction(PersonSheetAction.ShowClicked(it)) },
            )
        }
    }
}

@Composable
private fun PersonPhoto(
    profileUrl: String?,
    height: Dp,
    closeLabel: String,
    onCloseClicked: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .testTag(PersonSheetTestTags.PHOTO_TEST_TAG),
    ) {
        CastPlaceholder(imageUrl = profileUrl, modifier = Modifier.fillMaxSize())

        AsyncImageComposable(
            model = profileUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = FaceAlignment,
            modifier = Modifier.fillMaxSize(),
        )

        CloseButton(
            label = closeLabel,
            onClick = onCloseClicked,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

@Composable
private fun CloseButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.padding(top = TvManiacSpacing.xSmall)) {
        ScrimButton(
            onClick = onClick,
            alpha = 0.6f,
            modifier = Modifier.testTag(PersonSheetTestTags.CLOSE_BUTTON_TEST_TAG),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun OtherShows(
    title: String,
    shows: ImmutableList<PersonShowModel>,
    onShowClicked: (Long) -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val isLargeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val maxLines = if (isLargeText) Int.MAX_VALUE else 2

    Column(modifier = Modifier.padding(top = TvManiacSpacing.xSmall, bottom = TvManiacSpacing.large)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xSmall)
                .semantics { heading() },
        )

        LazyRow(
            state = lazyListState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
            contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
            modifier = Modifier.testTag(PersonSheetTestTags.OTHER_SHOWS_LIST_TEST_TAG),
        ) {
            items(
                items = shows,
                key = { it.id },
                contentType = { "Show" },
            ) { show ->
                PosterCard(
                    imageUrl = show.posterUrl,
                    onClick = { onShowClicked(show.id) },
                    modifier = Modifier
                        .testTag(PersonSheetTestTags.show(show.id))
                        .then(if (isLargeText) Modifier.fillParentMaxWidth() else Modifier),
                    footer = {
                        Text(
                            text = show.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = maxLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = TvManiacSpacing.xSmall),
                        )
                        show.role?.takeIf { it.isNotEmpty() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = maxLines,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PersonSheetPreview(
    @PreviewParameter(PersonSheetPreviewParameterProvider::class) state: PersonSheetState,
) {
    PersonSheet(state = state, onAction = {})
}
