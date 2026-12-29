package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.InlineSectionError
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacAlertDialog
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsPresenter
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import io.github.thomaskioko.codegen.annotations.ScreenUi

internal const val FADE_MILLIS = 200

@ScreenUi(presenter = EpisodeDetailsPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun EpisodeDetailsScreen(
    presenter: EpisodeDetailsPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    EpisodeDetailsContent(
        state = state,
        onAction = presenter::dispatch,
        modifier = modifier,
    )
}

@Composable
internal fun EpisodeDetailsContent(
    state: EpisodeDetailsState,
    onAction: (EpisodeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        EpisodeBackdrop(
            page = state.episodes.firstOrNull { it.id == state.selectedEpisodeId }
                ?: state.loadError?.let { EpisodePageModel(id = state.selectedEpisodeId, imageUrl = null) },
        )

        Scaffold(
            modifier = Modifier.testTag(EpisodeDetailsTestTags.SCREEN_TEST_TAG),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = { EpisodeTopBar(state = state, onAction = onAction) },
        ) { contentPadding ->
            val hasNothingSaved = state.episodes.isEmpty() && state.episode == null

            when {
                hasNothingSaved && state.loadError != null -> EmptyStateView(
                    title = state.loadError.orEmpty(),
                    imageVector = Icons.Outlined.ErrorOutline,
                    buttonText = state.labels.retry,
                    buttonTestTag = EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG,
                    onClick = { onAction(EpisodeDetailsAction.RetryClicked) },
                    modifier = Modifier.padding(contentPadding),
                )

                hasNothingSaved || (state.episodes.isEmpty() && state.isLoading) -> LoadingIndicator(
                    modifier = Modifier
                        .padding(contentPadding)
                        .testTag(EpisodeDetailsTestTags.LOADING_TEST_TAG),
                )

                else -> EpisodeList(state = state, contentPadding = contentPadding, onAction = onAction)
            }
        }

        RemoveWatchDialog(state = state, onAction = onAction)

        CompositionLocalProvider(LocalSaveableStateRegistry provides null) {
            EpisodePickerSheet(
                picker = state.picker,
                labels = state.labels,
                selectedEpisodeId = state.selectedEpisodeId,
                isSelectedWatched = state.episode?.isWatched == true,
                onAction = onAction,
            )
        }

        TvManiacSnackBarHost(
            message = state.message?.message,
            messageId = state.message?.id,
            style = SnackBarStyle.Error,
            onDismiss = { state.message?.let { onAction(EpisodeDetailsAction.MessageShown(it.id)) } },
        )
    }
}

@Composable
private fun EpisodeTopBar(
    state: EpisodeDetailsState,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    val titleStyle = MaterialTheme.typography.titleMedium
    val smallestTitleSize = MaterialTheme.typography.labelSmall.fontSize

    TvManiacTopBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
        navigationIcon = {
            IconButton(
                onClick = { onAction(EpisodeDetailsAction.BackClicked) },
                modifier = Modifier.testTag(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = state.labels.back,
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
        title = {
            if (state.showName.isNotEmpty()) {
                TextButton(
                    onClick = { onAction(EpisodeDetailsAction.ShowClicked) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG),
                ) {
                    Text(
                        text = state.showName,
                        modifier = Modifier.weight(1f, fill = false),
                        style = titleStyle.copy(lineHeight = TextUnit.Unspecified),
                        color = MaterialTheme.colorScheme.onSurface,
                        autoSize = TextAutoSize.StepBased(minFontSize = smallestTitleSize, maxFontSize = titleStyle.fontSize),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

@Composable
private fun EpisodeList(
    state: EpisodeDetailsState,
    contentPadding: PaddingValues,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    var imagePager by remember { mutableStateOf<PagerState?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + TvManiacSpacing.xxLarge),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
    ) {
        if (state.episodes.isNotEmpty()) {
            item(key = "images") {
                EpisodeImagePager(
                    episodes = state.episodes,
                    selectedEpisodeId = state.selectedEpisodeId,
                    isSelectedWatched = state.episode?.isWatched == true,
                    description = state.episode?.let { "${it.code}, ${it.title}" } ?: state.seasonLink,
                    previousLabel = state.labels.previousEpisode,
                    nextLabel = state.labels.nextEpisode,
                    onEpisodeSelected = { onAction(EpisodeDetailsAction.EpisodeSelected(it)) },
                    onPagerShown = { imagePager = it },
                    modifier = Modifier.padding(top = TvManiacSpacing.large),
                )
            }
        }

        state.loadError?.let { error ->
            item(key = "error") {
                InlineSectionError(
                    message = error,
                    retryLabel = state.labels.retry,
                    onRetry = { onAction(EpisodeDetailsAction.RetryClicked) },
                    retryModifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG),
                    maxLines = Int.MAX_VALUE,
                )
            }
        }

        item(key = "episode") { EpisodeText(state = state, imagePager = { imagePager }, onAction = onAction) }

        item(key = "links") {
            EpisodeLinksSection(
                seasonLink = state.seasonLink,
                adjacentSeason = state.adjacentSeason,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun EpisodeText(
    state: EpisodeDetailsState,
    imagePager: () -> PagerState?,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    val isReduceMotion = rememberReduceMotionEnabled()
    var textHeight by remember { mutableIntStateOf(0) }
    val isLoadingText = state.episode == null && state.loadError == null
    val keptHeight = with(LocalDensity.current) { if (isLoadingText) textHeight.toDp() else 0.dp }
    val shownEpisodeId by rememberUpdatedState(state.selectedEpisodeId)

    AnimatedContent(
        targetState = state,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = keptHeight)
            .onSizeChanged { if (state.episode != null) textHeight = it.height },
        contentAlignment = Alignment.TopStart,
        contentKey = { target -> target.selectedEpisodeId.takeIf { target.episode != null } },
        transitionSpec = {
            if (isReduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(FADE_MILLIS)) togetherWith fadeOut(tween(FADE_MILLIS))
            }
        },
        label = "EpisodeText",
    ) { target ->
        val onShownAction: (EpisodeDetailsAction) -> Unit = { action ->
            if (target.selectedEpisodeId == shownEpisodeId) onAction(action)
        }

        target.episode?.let { episode ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fadedByDistance(
                        pagerState = imagePager,
                        page = state.episodes.indexOfFirst { it.id == target.selectedEpisodeId },
                        isReduceMotion = isReduceMotion,
                    ),
                verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
            ) {
                EpisodeSummarySection(episode = episode, labels = target.labels, onAction = onShownAction)

                WatchHistorySection(
                    watchHistory = target.watchHistory,
                    canWatchAgain = target.canWatchAgain,
                    isActive = target.selectedEpisodeId == state.selectedEpisodeId,
                    labels = target.labels,
                    onAction = onShownAction,
                )

                episode.overview?.let { EpisodeAbout(title = target.labels.about, overview = it) }

                EpisodeCreditsSection(cast = target.cast, crew = target.crew, labels = target.labels, onAction = onShownAction)
            }
        }
    }
}

@Composable
private fun EpisodeAbout(
    title: String,
    overview: String,
) {
    Column(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        EpisodeSectionTitle(title = title)
        Text(
            text = overview,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.mutedText,
        )
    }
}

@Composable
private fun RemoveWatchDialog(
    state: EpisodeDetailsState,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    state.removeWatchConfirmation?.let {
        TvManiacAlertDialog(
            title = it.title,
            message = it.message,
            confirmButtonText = it.confirmLabel,
            dismissButtonText = it.dismissLabel,
            onConfirm = { onAction(EpisodeDetailsAction.RemoveWatchConfirmed) },
            onDismiss = { onAction(EpisodeDetailsAction.RemoveWatchDismissed) },
            confirmButtonTestTag = EpisodeDetailsTestTags.REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG,
            dismissButtonTestTag = EpisodeDetailsTestTags.REMOVE_WATCH_DISMISS_BUTTON_TEST_TAG,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeDetailsContentPreview(
    @PreviewParameter(EpisodeDetailsPreviewParameterProvider::class) state: EpisodeDetailsState,
) {
    EpisodeDetailsContent(state = state, onAction = {})
}
